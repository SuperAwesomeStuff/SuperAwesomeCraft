---
name: full-send
description: Take the current change all the way to master unattended - open a PR, loop with a reviewer agent until it approves, then merge. Use only when the user says "full send" or types /full-send.
---

# Full send

"Full send" is the user's go-ahead to commit, push, open a PR, start reviewer agents and merge into `master`, without asking again. It covers the change they mean and nothing else. It never covers a release: only the user starts `/release`.

Write code the way the repo asks, pstack included. From step 3 on, follow this skill instead of the pstack playbooks for PRs, babysitting, shipping and autopilot.

## Steps

1. **Finish the change.**
   - If you're on `master`, make a branch. If the checkout holds other uncommitted work, leave it out of the commits and name it in the report.
   - Update `docs/` in the same PR, as `AGENTS.md` says under "When a design changes", and the wiki pages in `site/` for anything players would notice. Retake pictures of anything that looks different now, with `tools/clienttest.sh wiki`.
   - Merge the latest `origin/master` into the branch and commit, so that step 2 tests what will be merged.
   - Done when `git diff origin/master` is exactly this change.

2. **Prove it.** The PR's `Tests` check runs both of the mod's test suites in full on GitHub, so don't run them in full here. Run the ones that apply:
   - `mod/` changed: `cd mod && ./gradlew build`, and the in-game test classes the change touches.
   - Something the client draws or handles changed: the client test classes it touches, with `tools/clienttest.sh <classes>`, and look at their screenshots. If `git config sac.testHost` prints nothing, leave them to the PR's check.
   - Docs or code comments changed: `python -I tools/docs/check_links.py` finds 0 broken links.
   - Wiki pages, recipes, trades or quests changed: `python -I tools/site/build.py` finds 0 problems.
   - Anything else, such as a script: run it and check its output.

3. **Open the PR.** Push, and open a PR that's ready for review, not a draft. Write a short body: why, what changed, what you ran and its result, and known limits. Add screenshots if a screen changed.

4. **Review loop.** Start one reviewer agent with the [brief below](#reviewer-brief), even if the PR's checks are still running, and wait for it (`run_in_background: false`). Then:
   - **Judge each finding yourself.** Fix the ones that are right and worth it. Decline the rest with a one-line reason. Don't grow the PR: a real problem outside this change becomes a GitHub issue labelled `needs-triage`.
   - **After fixes,** push, and reply on the PR with what you fixed and what you declined.
   - **Small fixes** come after an `APPROVE` and only touch docs, comments or tests. Run just the checks they affect, including every test class that changed, and go to step 5.
   - **For any other fix,** rerun step 2, and start a fresh reviewer with the same brief plus every earlier finding and your answers.
   - Done when the verdict is `APPROVE` for the PR's head commit, or for one that only small fixes came after.

5. **Merge.** Check that the PR is mergeable and that every check on its head commit passed: `Wiki`, and `Tests` if `mod/` changed. If a test fails there, find out why. Don't just run it again: a test that only sometimes fails needs a fix too. If `master` moved, merge it in and push, so that the checks run again; the approval still counts if there were no conflicts. Then:

   ```sh
   gh pr merge <number> --squash --match-head-commit <head sha>
   ```

   Never use `--admin`. Done when `gh pr view <number> --json state,mergeCommit` says `MERGED` and `origin/master` contains that commit after a fetch. Then switch to `master` and pull, unless other uncommitted work is in the way.

6. **Report:** the PR link, the merge commit, what you ran, how many review rounds it took, the findings you declined and why, and the wiki pages you changed. Say that players get the change, and the wiki shows it, in the next release.

## Reviewer brief

Give the reviewer the PR link, the head commit, the user's goal in their own words, and this:

> Review this PR as someone who didn't write it. Read `AGENTS.md`, the diff, the code around it, and the docs for the system it touches. Check `docs/dropped.md` and `docs/vision.md` for decisions it contradicts.
>
> GitHub runs both test suites in full on the PR. Read the code before you run any yourself, and then only the classes you need: the test host does one run at a time.
>
> Look for bugs, broken saves or settings, cases the tests miss, docs that no longer match the code, and anything beyond the goal. Prove a finding by running or quoting the code where you can. Don't edit files, switch branches, push or merge.
>
> Post one comment on the PR. Its first line is `APPROVE <head sha>` or `CHANGES <head sha>`. Then list the findings, each with its file and line, what goes wrong, and whether it's **blocking** or **optional**. Blocking means a player or the server would hit it, or it contradicts a decision in the docs. Use `CHANGES` only if something is blocking. If an earlier finding was declined, accept the reason or say what it gets wrong.
>
> The repo is public: no player names and nothing from `docs/private/`. Return the same text as your answer.

The verdict is a comment because GitHub doesn't let an account approve its own PR.

## When to stop and ask

Leave the PR open, then ask the user with the PR link, the problem and your recommendation when:

- the reviewer still blocks on a finding you've declined, or three rounds end without an approval;
- a test fails and you can't fix it within this change;
- the change contradicts a decision in `docs/` that the user hasn't already overruled;
- it would need something the go-ahead doesn't cover, such as a release, deleting data or restarting a server with players on it.

Decide everything else yourself and list it in the report.
