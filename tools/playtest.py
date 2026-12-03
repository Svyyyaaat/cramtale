#!/usr/bin/env python3
"""Playtest: a Claude-played learner plays a story through `cli play`, one line at a time.

    python3 tools/playtest.py CLI_DIR OUT_DIR PREMISE_FILE PERSONA_FILE TURNS

The player sees only what a player sees (the passages and their own lines) and answers each passage
in short learner Japanese, or presses "continue". Writes OUT_DIR/transcript.txt (the format the
rubric reviewer reads: world setup, passages, `> ` player lines) and keeps the story in OUT_DIR/story.
Needs `claude` on PATH; run from the repo root (local/jmdict.sqlite, local/deck.jsonl).
"""
import os
import random
import re
import subprocess
import sys

cli, out, premise_file, persona_file, turns = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4], int(sys.argv[5])
premise = open(premise_file, encoding="utf-8").read().strip()
persona = open(persona_file, encoding="utf-8").read().strip()
# "[continue 0.5]" in a persona: that share of turns is a plain continue, whatever the player model would write
m = re.search(r"\[continue ([0-9.]+)\]", persona)
continue_rate = float(m.group(1)) if m else 0.0
persona = re.sub(r"\[continue [0-9.]+\]", "", persona).strip()
os.makedirs(out, exist_ok=True)
story = os.path.join(out, "story")
script = os.path.join(out, "line.txt")
transcript = os.path.join(out, "transcript.txt")
env = dict(os.environ, LC_ALL="C.UTF-8")

PLAYER = """You are playing a text roleplaying game on your phone. The game is in Japanese; you are learning Japanese
(about 5,000 words) and play to practise reading. You write your character's actions and words in short, simple
Japanese, the way a learner does (small mistakes are fine and natural). You only know what the passages showed you.

The premise you chose for your story (you know this about your character; nothing else unless the story shows it):
{premise}

How you play:
{persona}

The story so far (your own lines start with "> "; an empty "> " means you pressed continue):
{story}

Write your next line: what your character says (in 「」) and/or does, one or two short sentences of Japanese.
To just keep reading without acting, write exactly: (continue)
Output only the line, nothing else."""


def run(line):
    with open(script, "w", encoding="utf-8") as f:
        f.write(line + "\n" if line is not None else "")
    cmd = [os.path.join(cli, "bin", "cli"), "play", "--dir", story, "--jmdict", "local/jmdict.sqlite",
           "--deck", "local/deck.jsonl", "--claude-code", "yes", "--chapter-turns", "12", "--seed", premise,
           "--script", script] + (["--simple", "yes"] if os.environ.get("SIMPLE") else [])
    for attempt in range(3):
        p = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", env=env)
        # what the checks caught and what the rewrite left: to see whether a rule is enforced, not only written
        with open(os.path.join(out, "checks.log"), "a", encoding="utf-8") as f:
            f.write("".join(l + "\n" for l in p.stderr.splitlines() if "check" in l or "violation" in l or "rewrite" in l))
        if p.returncode == 0:
            return p.stdout
        with open(os.path.join(out, "errors.log"), "a", encoding="utf-8") as f:
            f.write(p.stderr[-3000:] + "\n----\n")
    sys.exit("cli failed 3 times; see errors.log")


def player(story_text):
    prompt = PLAYER.format(premise=premise, persona=persona, story=story_text[-9000:])
    for attempt in range(3):
        p = subprocess.run(["claude", "-p", "--model", "sonnet", "--tools", "", "--strict-mcp-config",
                            "--no-session-persistence", "--disable-slash-commands", "--setting-sources", ""],
                           input=prompt, capture_output=True, text=True, encoding="utf-8")
        line = p.stdout.strip().splitlines()[-1].strip() if p.stdout.strip() else ""
        if line:
            return "" if "(continue)" in line else line.lstrip("> ").strip()
    return ""


def passages_only(stdout):
    """The new passage(s): what follows the last `> ` line (a run reprints the waiting passage first)."""
    lines = stdout.split("\n")
    idx = max((i for i, l in enumerate(lines) if l.startswith("> ")), default=-1)
    body = lines[idx + 1:] if idx >= 0 else lines
    return "\n".join(l for l in body if not l.startswith("== story so far") and not l.startswith("spent:")
                     and not l.startswith("(no chapter")).strip()


text = ""
if os.path.exists(transcript):
    text = open(transcript, encoding="utf-8").read()
    done = len(re.findall(r"^> ", text, re.M))
else:
    first = run(None)
    text = first.split("== story so far")[0].rstrip() + "\n"
    open(transcript, "w", encoding="utf-8").write(text)
    done = 0
def player_view(t):
    """What the player sees: the passages and their own lines, not the world setup or the review-word notes."""
    m = re.search(r"^You: .*?\n\s*\n", t, re.M | re.S)
    t = t[m.end():] if m else t
    return re.sub(r"\n\s*(review words used).*", "", t)


for i in range(done, turns):
    line = "" if random.random() < continue_rate else player(player_view(text))
    new = passages_only(run(line))
    text += f"\n> {line}\n{new}\n"
    open(transcript, "w", encoding="utf-8").write(text)
    print(f"{out}: turn {i + 1}: {line or '(continue)'}", flush=True)
