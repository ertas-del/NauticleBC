---
id: machinery.electrical.protection-and-distribution
title: "Electrical protection, generators and distribution"
module: machinery
tickets: [svmo]
order: 210
summary: Fuses and circuit breakers, earth faults and earth lamps, generators, alternators and motors, measuring generator load, paralleling, blackout, essential and emergency buses, and the special circuits for alarms and navigation lights.
objectives:
  - Explain what fuses and circuit breakers do and the rules for replacing or resetting them.
  - Explain what an earth fault is and how earth lamps show it.
  - Distinguish a generator, alternator and motor.
  - Describe paralleling generators and why it is done.
  - Define blackout, essential bus and emergency bus.
  - Describe the protection and supply of navigation-light and alarm circuits.
prerequisites: [machinery.electrical.basics-and-meters]
estimated_minutes: 15
key_facts:
  - "A fuse protects a circuit by melting when current is too high. Replace it only with one of the same rating, after finding the cause."
  - "A circuit breaker trips on overload or a short circuit and can be reset. Reset only after finding and fixing the cause."
  - "An earth fault is an unintended connection between a live conductor and the hull. On an insulated system, earth lamps show it: the lamp on the faulty line goes dim or dark."
  - "A generator or alternator turns mechanical energy into electrical energy. A motor does the reverse."
  - "Paralleling means connecting two generators to the same bus so they share the load and one can be taken off without a blackout."
  - "A blackout is the total loss of main electrical power. The emergency bus is supplied from the emergency generator or batteries."
figures:
  - id: svmo-earth-lamps
    caption: "Earth lamps"
    alt: "Two circuits, each with line 1, line 2 and two lamps wired from each line to the hull. With no fault, both lamps glow the same. With an earth fault on line 2, the lamp on line 2 goes dark and the lamp on line 1 glows bright. To find the fault, switch circuits off one at a time until the lamps glow evenly again."
source_ids: [tp14814e, tp2293-2016]
review_status: needs_expert_review
---

# Electrical protection, generators and distribution

Electricity is dangerous in two ways: it can injure people, and it can start a fire. Protective devices exist to stop
both. This lesson covers the devices you will meet, how generators supply the vessel, and the circuits that must never
fail.

## Fuses

A ==fuse== has a thin wire that melts when the current is too high, cutting the circuit before the cables overheat.

- Replace it only with a fuse of the ==same rating and type==. A bigger fuse defeats the protection.
- Isolate the circuit first.
- Never bridge a fuse with wire or foil.
- A fuse that blows again straight away means there is a fault. Find it before trying again.

## Circuit breakers

A ==circuit breaker== trips (opens) automatically on overload or short circuit and can be reset by hand. Thermal
breakers need to cool for a short time before they will reset. ==Do not keep resetting a breaker that trips==. That is
a warning that something is wrong. Find and fix the cause first.

## Earth faults and earth lamps

{{figure:svmo-earth-lamps}}

An ==earth fault== (or ground fault) occurs when a live conductor touches the hull or a metal frame. On larger vessels
the distribution system is ==insulated== from the hull so that one earth fault does not stop the supply, but you must
find and fix it before a second one causes a short circuit.

==Earth lamps== are two lamps connected between the two lines and earth. With no fault they glow equally. If one line
earths, ==the lamp on that line goes dim or dark== and the other glows brightly. You then isolate circuits one at a
time until the lamps even out again, which tells you which circuit has the fault.

## Generators, alternators and motors

| Machine | Converts | Notes |
|---|---|---|
| ==Generator== | mechanical → electrical | Often used for any machine that makes electricity; strictly, a DC machine |
| ==Alternator== | mechanical → electrical (AC) | Driven by an engine; most small vessel charging systems |
| ==Motor== | electrical → mechanical | Runs pumps, winches, steering, fans |

Generator load is read from an ==ammeter== (current), often with a ==kilowatt meter==. Never exceed the rated load.

## Paralleling generators

On vessels with more than one generator you can connect them to the same busbar, which is called ==paralleling==. This
lets them ==share the load== and lets you change from one set to another without a blackout. Before connecting the
incoming generator it must match the bus in ==voltage, frequency and phase==, usually shown by a synchroscope or
synchronising lamps. On a small vessel with one generator you may never do this, but the syllabus expects you to know
the idea.

## Bus bars and emergencies

- **Blackout:** total loss of main power. The standby generator starts or you start it, and the ==emergency
  generator== or batteries supply the emergency services.
- **Essential bus:** supplies equipment essential to propulsion and safety.
- **Emergency bus:** supplied from the emergency generator or a battery, for emergency lighting, communications,
  steering and navigation lights.
- **Non-essential trip:** if the generator is overloaded, a ==non-essential trip== opens first to shed load and
  protect the essential services.

## Navigation lights and alarms

==Navigation-light circuits== and ==alarm circuits== are separate, protected circuits with their own supply and
usually a ==failure alarm== to warn when a lamp or the circuit fails. They must also be backed up by emergency power.
Do not use them for other loads.

## A BC engine-room example

On a night charter in Johnstone Strait, the navigation light failure alarm sounds on the bridge. You check the
panel and find the starboard side light fuse has blown. You find a chafed wire shorting to the hull. You tape and
re-run the wire, fit a correct-rated fuse, and test the light. You log the repair and tell the master. You did not
fit a larger fuse to "make it work".

## Common mistakes

- Replacing a fuse with a higher rating.
- Resetting a breaker again and again without finding the fault.
- Ignoring a dim earth lamp because "the lights still work".
- Using the navigation-light circuit to run other loads.

## Check yourself

1. What does a fuse do, and how must it be replaced?
2. What happens to the earth lamps when one line earths?
3. What is the difference between an alternator and a motor?
4. Why do vessels parallel their generators?
5. What is the emergency bus for?

---

*Study aid, not an operating manual. This lesson is written in original words from the syllabus in TP 2293 Chapter 33
and the SVMO study guide TP 14814E. Follow your vessel's electrical procedures.*
