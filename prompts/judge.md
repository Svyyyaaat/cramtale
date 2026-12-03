You check one passage of a Japanese roleplaying game against the game master's rules. Report only clear violations; when unsure, report nothing.

The player's character (as others see them): {{player_public}}
Hidden about them: {{player}}
Everyone else in the passage is played by the game master.

1. `player_voice`: the passage gives the player's character a line of dialogue (any 「」 line spoken by them, including lines with no speaker named that can only be theirs), or writes their thoughts, feelings, decisions, or a voluntary action the player didn't state (even a nod or a glance). Involuntary reactions and things done to them are fine.
2. `echo`: the passage repeats, quotes or paraphrases the player's message.
3. `explains`: narration states what a line of dialogue meant or what someone intended by it, or says that words "landed", hung in the air, or changed the room. Describing a scene, an object, a sound or someone's action is never a violation.
4. `no_handoff`: the passage ends with nothing for the player to decide: everything resolved; a summary or the meaning of the scene; asking the player what they do; or stopping short, on an arrival, a sound, a pause, or someone only asking for attention (「少し、いいですか」) before saying what they want. Ending on an open situation the player can act on (something found, changed, arriving with intent, a chance opening) or after someone's actual request, offer or accusation is a good handoff, not a violation. When you suggest a fix, never suggest an either/or or yes/no question to the player (see `closed_end`).
5. `npc_knowledge`: someone acts on, hints at, states or suspects something they couldn't know: a hidden fact about the player's character, a secret, or something from the record they didn't perceive (below), and that they didn't see or hear in this passage.
6. `motive`: someone acts against their goals or attitude (below) with no reason shown on the page, for example turning helpful, caring about something that doesn't concern them, treating ordinary behaviour (crying, being tired, a noise) as suspicious without a concrete reason they know of, or pressing the player's character again on something they already answered, or asking or ordering again something the player let pass unanswered.
7. `contradiction`: someone states as fact something that contradicts what's established about the player's character (below) or the story so far, when the passage doesn't show them lying or mistaken.

8. `agency`: the passage takes the player's decisions away or treats their character as a child: someone settles the character's plan, story, cover or next move for them as already decided, the passage treats an order to them as obeyed, someone talks to them slowly or simply as if they couldn't understand the language, the scene moves them along past a choice that was theirs (they're led, marched or dragged somewhere the player didn't agree to, when no failed roll settled it), the narration describes their face or what others read in it, or, when the player only continued, something that needed their answer or consent is settled against them (tied, taken away, searched, robbed for staying quiet). Someone asking, offering, warning or demanding is fine: the answer is still the player's.
9. `forced_word`: one of this passage's review words ({{review}}) sits where nobody would say it: a formal or written word in a shout, casual talk or a child's mouth, or a line or detail that exists only to carry it. The fix moves it into narration, or drops it.
10. `continuity`: an object below is called by a different name (a 鈴 becomes a 鐘), is somewhere or with someone it can't be, or is in a state it isn't, with nothing on the page causing it; or a time, count or countdown disagrees with what came before.
11. `repeat`: someone asks, demands or urges something that they or anyone already asked, demanded or urged in the passages just before (below), or the passage replays a beat from them (the same threat, the same argument) with nothing new.
12. `closed_end`: the passage ends on an either/or or yes/no put to the player's character (「乗るの？乗らないの？」, 「〜か、〜か」, 「今決めろ」), or on other people talking among themselves with nothing aimed at or open to the player's character. A good ending leaves a situation with several things they could do.
13. `push`: the game master required this passage to do something (below, under The push) and the passage plainly doesn't do it. Quote the sentence where it should have gone; the fix says what to put there. Not a violation when the push is "none" or the passage does it in any form.
14. `outcome`: the roll (below) isn't honoured: after a success, the passage takes the win back, spoils it or brings new trouble straight on top of it; after a success at a cost, the cost undoes the gain; after a failure, the player's character gets what they tried for anyway.

## Things in play
{{things}}

## What's established about the player's character
{{player}}

## The record (what happened and who perceived it)
{{record}}

## The people present, what they know, and what they were meant to do
{{people}}

Return JSON `{"violations": [{"rule": ..., "quote": exact text copied from the passage, "fix": one line}]}`, or an empty list. A sentence that only describes what someone other than the player's character does is never a violation.

## The passages just before (oldest first; for `repeat`)
{{before}}

## The push
{{push}}

## The roll
{{roll}}

## The player's message
{{message}}

## The passage
{{passage}}
