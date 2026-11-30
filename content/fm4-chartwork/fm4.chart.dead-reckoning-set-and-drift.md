---
id: fm4.chart.dead-reckoning-set-and-drift
title: "Dead reckoning, set and drift, and course made good"
module: fm4-chartwork
tickets: [fishing-master-4, master-150gt-domestic]
order: 230
summary: "How to find a DR position, the effect of wind and current, estimated position, speed over the ground and course made good, and a course to steer allowing for current."
objectives:
  - "Find a DR position from course, speed and time."
  - "Explain set, drift and leeway."
  - "Find an estimated position and the course made good and speed over ground."
  - "Work out a course to steer to counter a current."
prerequisites: []
estimated_minutes: 18
key_facts:
  - "DR position: plot the true course from the last fix and measure speed \u00d7 time along it."
  - "Estimated position (EP): DR position plus the effect of current (set and drift) and leeway."
  - "Course made good and speed over the ground are found from two fixes."
figures:
  - id: chartwork-current-triangles
    caption: "Current triangles: course to steer and the EP"
    alt: "Top: course to steer. Track 090 from A. Current AC is 2 nm toward 040. An 8 nm arc from C cuts the track at D. CD is the course to steer, 101 true, and AD is 9.1 knots made good. Bottom: from a fix at 1000, steering 270 at 8 knots for 2 hours gives a DR. The current carries her 3 nm south, to the EP. Made good: 259 true at 8.1 knots. One arrowhead marks the water track, two the ground track, three the current."
source_ids: [tp2293-2016, mpr-sor-2007-115]
review_status: needs_expert_review
---

# Dead reckoning, set and drift, and course made good

Between fixes, you keep track by dead reckoning, then correct it for wind and current.

## Dead reckoning (DR)

1. Plot the last ==fix==.
2. Draw the ==true course== steered.
3. Distance = ==speed through the water × time==.
4. Mark the DR position and the time.

Keep the plot going. Mark a DR at least every hour and after any change of course or speed.

## Set, drift and leeway

- ==Set==: the direction the current flows toward.
- ==Drift==: the speed of the current in knots.
- ==Leeway==: the sideways slip caused by wind.

They push the vessel off its DR track. The vessel moves through the water on one track and the water moves over the ground.

## Estimated position (EP)

From the DR position, draw the current's push: direction = set, distance = drift × time. The new point is the ==estimated position==.

**Example.** Course 090°T, speed 8 knots, 2 hours. DR distance 16 NM along 090°. Current sets 180°T at 2 knots for 2 hours = 4 NM. Draw 4 NM toward 180° from the DR point. That is the EP.

## Course made good and speed over ground

Join the fix to the EP (or between two fixes).

In the example: 16 NM east and 4 NM south.

```
Course made good: tan θ = 4/16 → 14° south of east → 104°T
Distance made good: √(16² + 4²) = 16.5 NM
Speed over ground: 16.5 ÷ 2 = 8.25 knots
```

## Course to steer allowing for current

{{figure:chartwork-current-triangles}}

To make good a track of 090°T against a current setting 180°T at 2 knots with a speed through the water of 8 knots, steer a little into the current (north of the track).

```
sin(angle) = 2 ÷ 8 = 0.25 → angle 14.5°
Course to steer = 090° − 14.5° ≈ 076°T
Speed over ground ≈ 8 × cos 14.5° ≈ 7.7 knots
```

Check the chart plot with a current triangle: your course and speed, plus the current, gives the resultant.

## Judging speed over ground between fixes

Distance between two fixes ÷ time between them = speed over ground. Direction of the line joining them is the ==course made good==.

## A BC example

Running home to Port Alberni with the ebb setting you southwest at 2 knots, a skipper holds a compass course that is a little north of the track and checks every half hour that the bearing to the entrance isn't changing.

## Common mistakes

- Treating DR as certain. It drifts.
- Forgetting to allow for current over the full time.
- Using speed over ground when plotting a DR from the log speed.
- Not marking times on the plot.

## Check yourself

1. What is the difference between DR and EP?
2. A 2-knot current for 3 hours moves a boat how far?
3. How do you find speed over ground?

---

*Study aid, not an operating manual or official training. Written in original words from the Fishing Master, Fourth Class syllabus in TP 2293 and the Marine Personnel Regulations. Always confirm current requirements with Transport Canada and follow your vessel's stability booklet and approved procedures.*
