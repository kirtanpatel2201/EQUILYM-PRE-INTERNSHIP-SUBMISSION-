# Soft Skills (HR) — Detailed Study Notes & Reference Summary

**Prepared for:** Internship Training Submission  
**Total Duration:** 6 Days (2 Days per topic)

| Topic | Sub-topic | Reference URL | Duration (Days) |
| :--- | :--- | :--- | :---: |
| Soft skills | Self Awareness | https://www.coursera.org/learn/self-awareness | 2 |
| Soft skills | Effective Communications | https://www.coursera.org/learn/communication-in-the-workplace | 2 |
| Soft skills | Decision Making | https://www.coursera.org/learn/problem-solving | 2 |

---

## 1. Self Awareness (2 Days)

- **Reference:** https://www.coursera.org/learn/self-awareness
- **Core Idea:** Self-awareness is the ability to honestly observe your own thoughts, emotions, habits, strengths, weaknesses, and values — and understand how those affect both your work and the people around you.

### 1.1 Internal vs. External Self-Awareness
- **Internal Self-Awareness** — knowing *yourself* clearly:
  - What energizes you vs. what drains you (e.g., debugging backend flows vs. presenting status decks).
  - Your personal values (quality, speed, ownership, curiosity, fairness).
  - Your emotional triggers (e.g., feeling defensive when a PR gets many comments, rushing when a deadline is close).
  - Your working style (deep solo focus vs. pairing, mornings vs. afternoons).
- **External Self-Awareness** — knowing *how others experience you*:
  - How teammates read your tone in Slack/Teams messages or PR comments.
  - Whether people feel comfortable asking you questions or raising blockers around you.
  - Gaps between *your intent* (being direct and efficient) and *your impact* (coming across as curt or dismissive).

> Strong performers balance both: internal awareness without external awareness can turn into blind spots; external awareness without internal awareness can turn into people-pleasing and burnout.

### 1.2 Useful Self-Awareness Frameworks
- **Johari Window:**
  - *Open Area* — known to you and others (share skills, expectations, and working norms clearly).
  - *Blind Spot* — visible to others, hidden from you (shrink this through regular feedback).
  - *Hidden Area* — known only to you (disclose blockers, uncertainty, or workload early before they hurt delivery).
  - *Unknown Area* — undiscovered potential (explore through stretch tasks, new modules, and pairing).
- **SWOT Snapshot (Personal):**
  - *Strengths* — reliable debugging, fast learning, clear notes.
  - *Weaknesses* — hesitating to ask for help early, skipping edge-case estimates.
  - *Opportunities* — leading a sprint demo, writing team docs, mentoring peers.
  - *Threats* — multitasking across tickets, burnout during release weeks.
- **Trigger → Pause → Response Loop:**
  1. Notice physical or mental signs of frustration (tight jaw, rushing to reply, irritation).
  2. Pause (take a breath, wait 5 minutes before replying to a sharp email/comment).
  3. Choose an intentional, problem-focused response rather than an impulsive reaction.

### 1.3 Practical Workplace & Internship Applications
- **During Code Reviews:** Treat comments as feedback on the *code*, not on your *ability*. Ask *"Could you share why you prefer this approach?"* when something feels unclear.
- **When You Make a Mistake:** Own it quickly, state the impact plainly, propose the fix, and note what you'll do differently next time — avoid excuses or blaming tools/teammates.
- **When Stuck on a Task:** Notice when pride is stopping you from asking for help. Time-box solo debugging (e.g., 30–45 minutes), document what you already tried, and ask a focused question.
- **Asking Better Feedback Questions:**
  - Avoid: *"How am I doing?"* (usually gets vague praise).
  - Prefer: *"In my last PR/update, what's one thing that saved you time and one thing that slowed you down?"*

### 1.4 Common Pitfalls
- Asking **"Why did this happen to me?"** (rumination) instead of **"What can I learn or change next?"** (action).
- Confusing confidence with knowing everything — real confidence includes saying *"I don't know yet, I'll check and confirm by 4 PM."*
- Ignoring energy management and thinking longer hours automatically mean better output.

### 1.5 Two-Day Action Plan & Exercises
- **Day 1:** Write a 1-page personal profile listing 3 strengths, 2 growth areas, 2 stress triggers, and 1 recurring habit that helps your focus. Track your mood/energy at noon and end-of-day.
- **Day 2:** Ask one mentor or teammate for one specific piece of feedback. After your next meeting or review, write a 3-line reflection: *What went well? What surprised me? What will I adjust tomorrow?*

---

## 2. Effective Communications (2 Days)

- **Reference:** https://www.coursera.org/learn/communication-in-the-workplace
- **Core Idea:** Effective communication isn't about talking the most or using big words — it's about making sure the right person understands the right message, with the right context and tone, and knows what action (if any) is expected next.

### 2.1 The 7 Cs of Professional Communication
1. **Clear** — state the main point up front; avoid burying the ask in paragraph four.
2. **Concise** — cut filler words so busy readers can scan quickly.
3. **Concrete** — use exact facts, ticket IDs, dates, and error messages instead of *"it's kind of broken."*
4. **Correct** — double-check names, numbers, links, and grammar before hitting send.
5. **Coherent** — group related points logically with bullets or headings.
6. **Complete** — include who, what, when, and any blocker or dependency.
7. **Courteous** — keep tone respectful and collaborative, especially under pressure or disagreement.

### 2.2 Active Listening
Communication is half listening. Good active listening includes:
- **Full attention:** silence notifications and stop drafting your reply while the other person is speaking.
- **Paraphrasing to confirm:** *"Just to make sure we're aligned, you want pagination handled server-side first, and filters in the next PR?"*
- **Open clarifying questions:** *"What does success look like for this release?"*, *"Which edge case worries you most?"*
- **Listening for intent, not just words:** noticing when a stakeholder is worried about schedule risk, data accuracy, or customer impact.

### 2.3 Verbal, Written & Non-Verbal Communication
- **Daily Standup Structure (30–60 seconds):**
  - *Yesterday:* completed task / PR link.
  - *Today:* concrete goal.
  - *Blockers:* specific dependency and who can unblock it.
- **Written Updates & Emails (Context → Status → Ask / Next Step):**

```text
Subject: [Blocked] API pagination endpoint needs confirmation on sort order

Hi <Name>,

Context: I'm finishing the GET /api/v1/patients pagination task (Ticket #42).
Status: Offset/limit and response validation are implemented locally.
Question: Should default sorting be newest `created_at` first or alphabetical by name?
Next Step: Once confirmed, I'll update the query, add unit tests, and open the PR today.

Thanks,
Kirtan
```

- **Choosing the Right Channel:**
  - *Instant chat (Slack/Teams):* quick yes/no checks, sharing links, fast coordination.
  - *Email / Issue tracker / PR:* decisions, approvals, requirements, audit trails.
  - *Short call / Huddle:* misunderstandings, emotional topics, or back-and-forth threads exceeding 5–6 messages.
- **Non-Verbal & Meeting Etiquette:**
  - Keep camera/eye contact steady when speaking on calls, nod to show engagement, avoid interrupting, and send a 3-bullet recap of decisions and owners immediately after important meetings.

### 2.4 Adapting to Your Audience
- **To Engineers / Mentors:** focus on reproducible steps, logs, root cause, trade-offs, and exact code references.
- **To Product / Managers / HR:** focus on user impact, progress percentage, timeline risks, and decision options — minimize deep jargon.
- **Handling Disagreements Constructively:**
  - Use *"I noticed..."* / *"From my side..."* instead of accusatory *"You always..."*.
  - Separate the **problem** from the **person** — aim for *"How do we make this reliable?"* rather than *"Who broke it?"*.

### 2.5 Common Pitfalls
- Sending bare *"Hi"* messages and waiting for a reply before stating the question.
- Reporting a blocker without mentioning what you already tried.
- Saying *"Yes"* to unclear requirements and discovering the mismatch only at demo time.
- Writing overly defensive messages during tense deadlines.

### 2.6 Two-Day Action Plan & Exercises
- **Day 1:** Rewrite one messy status message or email using **Context → Status → Ask → Next Step**. Practice paraphrasing once during a call or discussion to verify alignment.
- **Day 2:** Deliver a crisp 45-second standup update without rambling. After a team meeting, draft a 3-bullet summary listing *Decisions made*, *Action items + owners*, and *Due dates*.

---

## 3. Decision Making & Problem Solving (2 Days)

- **Reference:** https://www.coursera.org/learn/problem-solving
- **Core Idea:** Good decision making isn't about always being lucky or taking forever to analyze — it's about following a repeatable, evidence-based process so your choices are explainable, balanced, and easy to revisit if facts change.

### 3.1 A Structured 6-Step Decision Process
1. **Define the Real Problem (not just the symptom):**
   - Use the **5 Whys** technique to dig past surface symptoms.
   - *Example:* PRs keep failing review → *Why?* Tests break → *Why?* Local env differs from CI → *Why?* No shared test config doc → Root problem is missing standardized test setup, not careless coding.
2. **Gather Relevant Facts & Constraints:**
   - Separate verified facts (logs, metrics, requirements) from assumptions.
   - List hard constraints: deadline, performance SLA, backward compatibility, team bandwidth, security rules.
3. **Generate Multiple Options (at least 2–3):**
   - Avoid binary "do it / don't do it" thinking; include a minimal safe option, a balanced option, and an ideal long-term option.
4. **Evaluate Trade-Offs Objectively:**
   - Compare options with a simple **Weighted Decision Matrix** (score 1–5):

| Criteria | Weight | Option A: Quick Hotfix | Option B: Proper Refactor | Option C: Feature Flag + Staged Fix |
| :--- | :---: | :---: | :---: | :---: |
| Delivery Speed | 30% | 5 | 2 | 4 |
| Reliability / Low Risk | 35% | 2 | 4 | 5 |
| Long-term Maintainability | 20% | 1 | 5 | 4 |
| Effort / Cost | 15% | 5 | 2 | 3 |
| **Weighted Score** | **100%** | **3.15** | **3.30** | **4.20** |

5. **Commit, Communicate & Act:**
   - Pick the best option within your time box.
   - Record *what* was chosen, *why* it beat alternatives, *who* owns execution, and *when* you will review results (like a lightweight ADR — Architecture Decision Record).
6. **Review & Learn from Outcomes:**
   - Separate **decision quality** from **luck**. A good process can still hit an unexpected surprise; capture what changed so future decisions improve.

### 3.2 Knowing Which Decisions Need Speed vs. Caution
- **Reversible ("Two-Way Door") Decisions:** easy to roll back (e.g., naming a variable, trying a UI tweak behind a flag). Decide quickly, test, and iterate.
- **Hard-to-Reverse ("One-Way Door") Decisions:** costly to undo (e.g., database schema breaks, deleting production data, choosing a core architecture). Gather input, prototype, and get peer review before committing.
- **Prioritization Helpers:**
  - *Eisenhower Matrix:* Urgent + Important (do now), Important + Not Urgent (schedule), Urgent + Not Important (coordinate/delegate), Neither (drop).
  - *Impact vs. Effort Grid:* tackle *High Impact / Low Effort* quick wins first.

### 3.3 Common Cognitive Biases to Watch Out For
- **Confirmation Bias:** only reading evidence that supports your favorite solution → *Counter:* actively ask *"What evidence would prove this idea wrong?"*
- **Anchoring Bias:** over-relying on the first estimate or idea heard in the room → *Counter:* estimate independently before group discussion.
- **Sunk Cost Fallacy:** sticking with a broken approach only because you already spent two days on it → *Counter:* ask *"If we started fresh today, would we still pick this path?"*
- **Analysis Paralysis:** over-researching low-stakes choices until the deadline passes → *Counter:* time-box research and treat reversible choices as experiments.
- **Groupthink:** agreeing silently to avoid awkwardness → *Counter:* assign someone to politely list the biggest risk or counter-argument.

### 3.4 Practical Example (Internship Engineering Scenario)
- **Situation:** An API endpoint slows down on a large table two days before demo.
- **Poor decision:** Rewrite the entire repository layer the night before (high risk, low certainty).
- **Strong decision:** Check `EXPLAIN` output, confirm a missing composite index + unbounded `SELECT` (facts), compare adding pagination + index vs. caching vs. rewrite (options), ship pagination + index behind tests now (lowest risk, high impact), and log follow-up query monitoring for next sprint (review loop).

### 3.5 Two-Day Action Plan & Exercises
- **Day 1:** Take one real technical or personal decision you're facing this week, apply the **5 Whys**, and list 3 distinct options with one pro and one con each.
- **Day 2:** Score those 3 options using a quick 4-row Decision Matrix, write a 4-line decision note (*Decision, Reason, Risk + Mitigation, Review Date*), and share it with a peer/mentor for a sanity check.

---

## 4. How All Three Skills Connect at Work

```text
Self Awareness           -> Stay calm, notice bias/triggers, know your blind spots
       |
       v
Effective Communication  -> Gather accurate context, confirm alignment, share options clearly
       |
       v
Decision Making          -> Weigh trade-offs with facts, commit transparently, review outcomes
```

## 5. Weekly Self-Assessment Checklist
- [ ] **Self Awareness:** Did I pause before reacting when frustrated, and ask for at least one specific piece of feedback?
- [ ] **Self Awareness:** Did I raise uncertainty or a blocker early instead of silently struggling?
- [ ] **Communication:** Were my standups, emails, and PR descriptions concise, structured, and easy to scan?
- [ ] **Communication:** Did I paraphrase to confirm understanding instead of assuming?
- [ ] **Decision Making:** Did I verify root cause and compare at least two options before committing?
- [ ] **Decision Making:** Did I document the *why* behind important choices so teammates can follow them later?

---

## 6. Reference Links
- **Self Awareness (Coursera):** https://www.coursera.org/learn/self-awareness
- **Effective Communications (Coursera):** https://www.coursera.org/learn/communication-in-the-workplace
- **Decision Making / Problem Solving (Coursera):** https://www.coursera.org/learn/problem-solving
