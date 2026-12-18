# ExcelExpansions 0.1.2 — README Q&A
**What is it?** An update to the server's expansion watcher — the part
that decides when the next storyline pack is "due" and offers it to
Mike as a tap card in chat.
**What changed?** "Active" now means a person, not an account: your
Java and Bedrock accounts count as one person and your hours add
together. You are active with more than 6 hours played in the last
14 days. The minimum group size for a pack to come due dropped from
3 active people to 2, matching the real roster. Mike's own accounts
and Rylie's never count (Mike's carry test traffic).
**How does a pack release?** Exactly like before: the watcher posts
ONE proposal card, Mike taps it (or not), one pack at a time. 0.1.2
never auto-releases anything.
**What happens to my progress/items?** Nothing. No player data,
worlds, or earned items change. The level store file gains new
fields; old entries load unchanged and start counting play minutes
from the update onward, so the first new proposal can only appear
after active players have banked 6+ hours since the update.
**How do I turn it off?** It is a watcher-only change; an admin can
raise watcher.active-floor in the config or roll back to the 0.1.1
jar (kept as the install backup). No config a player touches exists.
**What stays unchanged?** The dynamic floor (25), phase order,
seasonal windows, the strict-majority rule, and every pack's state.
