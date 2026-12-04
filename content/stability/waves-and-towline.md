---
id: stability.waves-and-towline
title: "Stability in following seas and under a towline"
module: stability
tickets: [master-limited-60gt, fishing-master-4, master-150gt-domestic]
order: 105
summary: Why a vessel loses stability with a wave crest amidships, how surf-riding, broaching and the two kinds of dangerous rolling happen in following seas, and how a towline pulling from the side heels a tug, with worked numbers and what to do.
objectives:
  - Explain why stability falls with a wave crest amidships and why following seas make it worse.
  - Describe surf-riding, broaching-to, synchronous rolling and parametric rolling, and the speed or course changes that avoid them.
  - Work out a deep-water wave length from its period and an approximate surf-riding speed.
  - Calculate the heeling moment from a sideways towline pull and the steady heel it causes, and say how to reduce it.
prerequisites: [stability.righting-lever-gz-curve, stability.rolling-period-test, seamanship.heavy-weather, seamanship.towing-and-girding]
estimated_minutes: 25
key_facts:
  - With a wave crest amidships and the ends in troughs, the underwater shape changes and stability is reduced; IMO guidance says this matters most for wave lengths of about 0.6 to 2.3 times the vessel's length, and the loss grows with wave height.
  - In a following sea the vessel stays on the crest longer, so the reduced stability lasts longer than in a head sea.
  - Surf-riding is when a vessel on the steep front of a wave is carried along with it; it can lead to broaching-to, a sudden swing of heading with a large heel that can capsize her.
  - IMO guidance warns that in a following sea surf-riding becomes possible above about 1.8 times the square root of the length in metres, in knots.
  - Deep-water wave length in metres is about 1.56 times the wave period in seconds squared.
  - Synchronous rolling happens when the wave encounter period is close to the vessel's natural roll period.
  - Parametric rolling happens when the encounter period is about equal to, or about half of, the natural roll period; it is more likely when stability is marginal.
  - In following or quartering seas, change speed, course or both to get out of the dangerous zone; do not run at the speed of the waves.
  - A towline pulling from the side heels the tug with a heeling moment equal to the pull times the vertical lever between the towing point and the propeller; the heeling lever is that moment divided by displacement.
  - For small angles, the steady heel from a towline is found from tan heel = heeling moment / (displacement x GM); a higher towing point or a harder pull gives more heel.
  - Towing stability checks compare the towline heeling lever curve with the GZ curve; Australian guidance uses 70 per cent of maximum bollard pull acting at 90 degrees.
source_ids: [stabw-imo-msc1-circ1228, stabw-uk-min357, stabw-imo-msc415, stabw-amsa-ges-2015-03, sea-c-fao-ftp517, sea-c-tc-tp15491, sea-c-tc-ssb-16-2020]
review_status: needs_expert_review
---

# Stability in following seas and under a towline

**Study aid only. Invented numbers.** The IMO guidance used here was written for merchant ships, and it says itself that it may be too strict for some vessels and too lenient for others. Your vessel's stability booklet and your own judgement come first.

## What you need to know

Everything in the stability lessons so far assumed calm water and a vessel left alone. The sea is not calm and the vessel is not always alone. Two things change the picture: the **waves** themselves, which change the shape of the hull that is in the water, and a **towline** (or anything else that pulls on the vessel from the side), which adds a heeling moment that her GZ has to fight. Both are behind many small-vessel capsizes, and both are about the same idea: the righting lever you have is smaller than the calm-water curve says, or the lever trying to tip you over is bigger than you thought.

## Stability on a wave

Picture the vessel sitting with a ==wave crest amidships==. The middle of the hull is deep in the water and the bow and stern are out over the troughs on either side. The waterplane, the slice of hull at the waterline, gets narrower at the ends, and the waterplane is what gives a vessel her metacentric height (see `stability.g-b-and-m`). Less waterplane at the ends means a lower metacentre and a ==smaller GM and GZ==. With a ==trough amidships== it is the other way round: the full ends are in the water and she is stiffer than usual.

IMO's guidance to masters (MSC.1/Circ.1228) says this loss matters most when the waves are about ==0.6 to 2.3 times the vessel's length== long, and that the loss is ==roughly proportional to wave height==. So steep, high waves about the length of your vessel are the bad ones.

In a head sea the crests rush past and the vessel spends only a moment on each one. In a ==following sea== the waves are going the same way as you, so they pass slowly, and the vessel can sit with the crest under her middle for many seconds. That is why ==following and quartering seas== are the dangerous ones: the stability is not only smaller, it stays smaller long enough for a gust, a turn or a breaking crest to finish the job.

### How long is a wave?

Out in deep water, a wave's length and its period (the time between crests passing a fixed point) are tied together:

==Wave length (m) = 1.56 x period (s) squared==

**Worked example 1.** An 18 m seiner (invented) is running home. The swell has a period of 4 s, and later of 6 s.

1. 4 s: 1.56 x 4 x 4 = **25 m** long.
2. 6 s: 1.56 x 6 x 6 = **56 m** long.
3. The danger range for an 18 m vessel is 0.6 x 18 = 10.8 m to 2.3 x 18 = 41.4 m.
4. The 4 s waves (25 m) are right in the range. The 6 s swell (56 m) is longer than the range, so the crest-amidships effect is smaller, though the swell can still be high and steep.

The formula is for deep water. In shallow water and over a bar the waves get shorter and steeper, which makes things worse, not better.

## Surf-riding and broaching

When a vessel is on the ==steep front of a wave==, the wave can pick her up and carry her along at its own speed. That is ==surf-riding==. While she surfs, the stern is high and the bow is low and digging in, the rudder is in disturbed water and steering gets poor. A small yaw then becomes a sudden swing broadside to the sea, which is ==broaching-to==: a sudden change of heading with a ==large heel== that can capsize her. In the worst case a very steep wave drives the bow under and flips her end over end (pitchpoling), which `seamanship.heavy-weather` covers.

The IMO guidance gives a rule of thumb for when surf-riding becomes possible in a following sea: above about

==1.8 x square root of the length in metres, in knots==

**Worked example 2.** For the same 18 m vessel: the square root of 18 is 4.24, and 1.8 x 4.24 = **7.6 knots**. Running before a steep sea faster than about 7 or 8 knots, she is in the zone where surf-riding can start. With the sea on the quarter rather than dead astern, the speed has to be higher before it happens, because only part of her speed is along the waves.

The cure is the one in the heavy-weather lesson and in the FAO fishing vessel advice: ==change speed, course or both== to get out of the zone, and do not run along at the speed of the waves. Slowing down so the crests pass under you is usually the first move; a sea anchor or drogue helps hold the stern to the sea.

## Two kinds of dangerous rolling

Every vessel has a natural roll period, the time for one full roll from one side to the other and back, which the `stability.rolling-period-test` lesson shows you how to time. The waves have an ==encounter period==, the time between crests as the vessel meets them, which depends on the wave period and on your own speed and heading. Two matches between them are dangerous:

- ==Synchronous rolling==: the encounter period is ==about the same as the roll period==. Each wave pushes just as the vessel is already rolling that way, like pushing a child on a swing, and the rolls build up. A tender vessel has a long roll period, which makes this more likely.
- ==Parametric rolling==: the vessel's stability goes up and down as she moves from trough to crest and back. If that happens at the right rate, the rolls grow even with the sea from ahead or astern. It happens when the encounter period is ==about equal to== the roll period, or ==about half== of it. In following and quartering seas it generally needs a very long roll period, which is a sign of ==marginal stability==.

Either way the answer is the same: change course or speed so the encounter period moves well away from the roll period and from half of it. A vessel that takes a long time to roll back up is telling you she is tender, and that in a following sea she has less in hand than you think.

## A towline pulling from the side

When a tug tows with the line straight astern, the pull runs fore and aft and does little to her stability. When the line swings out to the side, the pull acts at the towing point (a hook, bitt or winch), well above the place where the hull and propeller resist being dragged sideways. The pull and the resistance make a turning moment, and that moment heels the tug. The bigger the pull and the higher the towing point above the propeller, the bigger the moment:

==Heeling moment = towline pull x vertical lever==

where the vertical lever is the height of the towing point above the propeller centre (the measure the Australian guidance uses). Divide by displacement to get a ==heeling lever==, which can be drawn on the GZ curve:

==Heeling lever = heeling moment / displacement==

For small angles the steady heel comes from the same formula as a list from a moved weight:

==tan heel = heeling moment / (displacement x GM)==

**Worked example 3.** A tug (invented) of 80 t displacement and GM 0.70 m has a towline coming off on the beam with a pull of 3 t. The towing hook is 1.8 m above the propeller centre.

1. Heeling moment = 3 x 1.8 = **5.4 t.m**.
2. Heeling lever = 5.4 / 80 = **0.068 m**.
3. tan heel = 5.4 / (80 x 0.70) = 5.4 / 56 = 0.096, so the heel is about **5.5 degrees**.

**Worked example 4.** Same tug, but now she is pulling at 6 t and the line has been led over a point 2.5 m above the propeller.

1. Heeling moment = 6 x 2.5 = **15 t.m**.
2. tan heel = 15 / 56 = 0.268, so the heel is about **15 degrees**, nearly three times as much, from a pull twice as hard and a lever a bit higher.

At 15 degrees the small-angle formula is already rough, and the real answer comes from the GZ curve: where the heeling lever line crosses the GZ curve is where she settles, and the area between the two curves beyond that is what she has left to resist a gust or a wave. Formal checks for tugs (IMO's amendments to the Intact Stability Code in resolution MSC.415(97), and Australian guidance GES 2015/03) do exactly that comparison. The Australian check, for example, uses ==70 per cent of maximum bollard pull acting at 90 degrees== to the vessel. The IMO amendments call the two cases ==self-tripping== (the tug's own thrust against a line held out on the beam) and ==tow-tripping== (the tow dragging the tug sideways). Girding, in `seamanship.towing-and-girding`, is the extreme case where the line holds the tug broadside and she cannot get out.

What lowers the risk follows straight from the formula:

- Keep the ==towing point low==, where the vessel was designed to tow from; never lead a line over a higher point because it is handy.
- Keep the line ==astern==, and do not let the tow get alongside or ahead.
- Keep the pull down when the line is off the quarter; ease power before you turn.
- Have a ==quick release== and test it before the tow (Transport Canada's tug guidance asks for this).
- Keep freeing ports clear and openings closed, because a heeled tug takes water on deck fast.

The same physics applies to anything that pulls on a vessel from the side above her waterline, which is worth keeping in mind on deck when a load or a line is hauled from high up.

## Exam traps

- Saying a **trough** amidships reduces stability. It is the **crest** amidships, with the ends out of the water, that does.
- Thinking a following sea is the safe direction because it is "behind you". It is the one where the vessel sits longest on the crest and can surf and broach.
- Mixing up the two rollings: **synchronous** is encounter period about **equal** to roll period; **parametric** is about equal **or about half**.
- Forgetting that the towline heeling moment uses the **height** of the towing point above the propeller, not the length of the towline.
- Using the small-angle formula as if it held at large heels. Past about 10 to 15 degrees, use the GZ curve.

## Check yourself

1. Why does a crest amidships reduce stability, and why is it worse in a following sea?
2. What is the deep-water length of a wave with a 5 s period?
3. At about what speed could a 12 m vessel start to surf-ride in a following sea?
4. What is the difference between synchronous and parametric rolling?
5. A 50 t tug with GM 0.6 m has a 2 t beam pull 1.5 m above the propeller. About what is her steady heel?

(Answers: 1. the narrow ends in the troughs lower the metacentre; she stays on the crest longer. 2. 1.56 x 25 = 39 m. 3. 1.8 x 3.46 = about 6.2 knots. 4. synchronous: encounter period about the roll period; parametric: stability changing at about the roll period or half of it. 5. 3 t.m / 30 t.m = 0.1, about 5.7 degrees.)
