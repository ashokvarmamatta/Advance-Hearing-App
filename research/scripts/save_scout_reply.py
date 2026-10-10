"""Save a scout subagent's final reply from its JSONL transcript to its target file.

    python research/scripts/save_scout_reply.py <transcript.jsonl> <target.md> [--salvage]

Subagents cannot write files, so their deliverable is their final reply. This walks the
transcript, collects every string the assistant produced (text blocks and tool-call
inputs), and writes the LAST one that contains the marker "SCOUT ROUND" to the target,
byte for byte, under a short provenance header. With --salvage (the agent was stopped
before finishing) it writes every block that contains "CHECKPOINT" instead.
Prints the number of characters and of lead lines written. Exit code 1 if nothing matched.
"""
import json
import re
import sys


def strings(node):
    if isinstance(node, str):
        yield node
    elif isinstance(node, dict):
        for v in node.values():
            yield from strings(v)
    elif isinstance(node, list):
        for v in node:
            yield from strings(v)


def main():
    src, dst = sys.argv[1], sys.argv[2]
    salvage = "--salvage" in sys.argv
    found = []
    with open(src, encoding="utf-8", errors="ignore") as f:
        for line in f:
            try:
                rec = json.loads(line)
            except json.JSONDecodeError:
                continue
            msg = rec.get("message") if isinstance(rec, dict) else None
            if not isinstance(msg, dict) or msg.get("role") != "assistant":
                continue
            for s in strings(msg.get("content")):
                if ("CHECKPOINT" in s) if salvage else ("SCOUT ROUND" in s and len(s) > 2000):
                    found.append(s)
    if not found:
        print("nothing matched")
        return 1
    body = "\n\n".join(found) if salvage else found[-1]
    header = ("<!-- Saved by scripts/save_scout_reply.py from the subagent transcript; "
              "the text below is the subagent's reply, unedited. Role 02 output: leads only, "
              "nothing here is verified. -->\n\n")
    with open(dst, "w", encoding="utf-8", newline="\n") as f:
        f.write(header + body.rstrip("\n") + "\n")
    leads = len(re.findall(r"(?m)^\s*L\d+\. ", body))
    print(f"wrote {len(body)} chars, {leads} lead lines -> {dst}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
