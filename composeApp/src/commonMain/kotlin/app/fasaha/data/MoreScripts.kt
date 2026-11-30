package app.fasaha.data

/** A preloaded script: written for rich, natural English at an upper-intermediate level and above. */
data class BuiltInScript(
    val title: String,
    val topic: String,
    val text: String,
)

/**
 * Scripts added after the first one. They're added once, on first start or after an update, and
 * never again, so a script you delete stays deleted.
 */
object MoreScripts {
    val all: List<BuiltInScript> by lazy {
        listOf(
            BuiltInScript("The Weather Inside Your Head", "Psychology", MEMORY),
            BuiltInScript("The Ocean Above Us", "Science", AIR),
            BuiltInScript("The Art of Paying Attention", "Psychology", ATTENTION),
        )
    }

    private val MEMORY =
        """
The Weather Inside Your Head
How memory really works, and why it so often deceives us

[NARRATOR: warm and curious, like someone sharing a secret.]

CHAPTER 1: NOT A RECORDING

Most of us picture memory as a kind of archive. An experience happens, a copy is filed away, and later we retrieve it, as faithful as the day it was made. It is a comforting image. It is also almost entirely wrong.

Memory is not a recording; it is a reconstruction. Each time you recall an event, your brain rebuilds it from scattered fragments: a smell here, an emotion there, a vague sense of where you were standing. The gaps are filled, quietly and convincingly, with whatever seems plausible. You do not notice the seams, because the mind is a superb editor.

In the 1930s, the British psychologist Frederic Bartlett asked students to read an unfamiliar Native American folk tale and then retell it, again and again, over weeks and months. With every retelling, the story drifted. Strange details vanished. Unfamiliar events were reshaped into familiar ones. Canoes became boats; seal hunting became fishing. The students were not lying. They were remembering, which is something rather different from replaying.

CHAPTER 2: THE MALLEABLE PAST

Decades later, Elizabeth Loftus pushed the question further. In a now famous experiment, people watched a film of a car accident and were then asked how fast the cars were going when they "smashed into" each other. Others heard the word "hit". Those who heard "smashed" gave higher estimates, and a week later they were far more likely to recall broken glass at the scene. There had been no broken glass at all.

A single verb had rewritten the past.

Loftus went on to show that entirely false memories could be planted. With a little gentle suggestion, a sizeable minority of adults came to remember being lost in a shopping centre as children, an event that had never happened. Some described it in vivid, tearful detail.

The implications were sobering, particularly for the courtroom. Eyewitness testimony, long regarded as the gold standard of evidence, turned out to be alarmingly fragile. Confidence, it seems, is no guarantee of accuracy; we can be utterly certain and utterly mistaken at the same time.

CHAPTER 3: WHY FORGET AT ALL?

If memory is so unreliable, why did evolution settle for it? The answer may be that perfect memory is not as desirable as it sounds.

In the late nineteenth century, Hermann Ebbinghaus spent years memorising lists of meaningless syllables and testing himself at intervals. He plotted what we now call the forgetting curve: a steep decline within the first hours, followed by a long, gentle slope. Most of what we learn slips away almost at once.

Yet forgetting is not simply failure. A mind that kept every detail would drown in trivia, unable to see the forest for the trees. By letting the particulars fade, the brain is free to extract the pattern, the gist, the lesson. Forgetting, in this light, is a kind of housekeeping.

Ebbinghaus also noticed something hopeful. Each time he reviewed a list, the curve flattened. Memories that are revisited, especially just as they begin to fade, become remarkably durable. This principle, known as spaced repetition, lies behind every flashcard app that schedules your next review.

CHAPTER 4: LIVING WITH AN UNRELIABLE NARRATOR

So what are we to make of all this? Perhaps we should hold our memories a little more lightly. When two people remember the same argument differently, it is entirely possible that neither of them is being dishonest.

There is also something liberating here. Because memory is rebuilt each time we visit it, the stories we tell about our past are not fixed. We can return to old experiences with new understanding, and, in a sense, remember them differently.

Your memory, then, is less like a library and more like the weather: shaped by the present moment, endlessly shifting, and never quite the same twice.
        """.trimIndent()

    private val AIR =
        """
The Ocean Above Us
A short journey through the atmosphere that keeps us alive

[NARRATOR: calm and wondering. Wind in the background.]

CHAPTER 1: THE INVISIBLE SEA

We live at the bottom of an ocean. It is not made of water but of air, and it is so familiar that we scarcely notice it. Yet it presses on every square centimetre of your body with a weight of roughly one kilogram, the burden of a column of air reaching all the way to the edge of space.

You do not feel crushed because the air inside you pushes back with equal force. Only when the balance shifts, as your ears pop on a descending aeroplane, do you catch a glimpse of the enormous pressure you carry through every ordinary day.

In 1643, Evangelista Torricelli filled a glass tube with mercury, turned it upside down in a dish, and watched the column fall to about seventy-six centimetres and stop. The weight of the atmosphere, he realised, was holding it up. He had built the first barometer, and with it, proved that air has weight.

CHAPTER 2: A THIN AND FRAGILE SKIN

For all its importance, the atmosphere is astonishingly thin. If the Earth were the size of an apple, the breathable part of the air would be thinner than its skin. Half of all the air on the planet lies below about five and a half kilometres, lower than the summit of Everest.

This shallow layer is not uniform. In the lowest part, the troposphere, the air grows steadily colder as you climb, and nearly all our weather unfolds: clouds, storms, rain and snow. Above it lies the stratosphere, where a thin veil of ozone absorbs much of the sun's harmful ultraviolet light. Without that veil, life on land would be all but impossible.

Higher still, the air becomes so sparse that the boundary with space is a matter of definition rather than a clear edge. Meteors burn up there, and the shimmering curtains of the aurora are painted by particles from the sun.

CHAPTER 3: A GIFT FROM LIFE ITSELF

The air we breathe was not always breathable. For the first half of Earth's history, there was almost no free oxygen at all. It was tiny organisms in the oceans, cyanobacteria, that changed everything. Through photosynthesis, they released oxygen as a waste product, and over hundreds of millions of years it accumulated in the sea and then in the sky.

Scientists call this the Great Oxidation Event, which began around two and a half billion years ago. For many early life forms, oxygen was a poison, and they retreated or perished. For others, it was an opportunity: a powerful new source of energy that would eventually fuel complex life, including us.

Every breath you take, then, is a legacy of microscopic creatures that lived and died long before the first animal crawled out of the sea.

CHAPTER 4: A DELICATE BALANCE

Today, nitrogen makes up about seventy-eight per cent of the air and oxygen about twenty-one per cent. Carbon dioxide accounts for a tiny fraction, little more than four hundredths of one per cent, yet its influence is out of all proportion to its size. It traps heat, keeping the planet warm enough to sustain life.

That same property is why the steady rise in carbon dioxide since the Industrial Revolution matters so much. Small changes to this thin, invisible sea can have far-reaching consequences for the climate, the oceans and every living thing.

The next time you step outside and take a deep breath, it is worth pausing for a moment. Above you lies a vast and ancient ocean, shaped by life, sustained by balance, and far more fragile than it appears.
        """.trimIndent()

    private val ATTENTION =
        """
The Art of Paying Attention
What the science of focus can teach us about a distracted age

[NARRATOR: quiet and reflective. A slow piano.]

CHAPTER 1: THE SPOTLIGHT

At this very moment, your senses are flooded with information: the pressure of the chair beneath you, the hum of distant traffic, the faint glow at the edge of your vision. Almost none of it reaches your awareness. Your brain is ruthlessly selective, and the faculty that does the selecting is attention.

Psychologists often compare attention to a spotlight. Whatever falls within its beam is vivid and detailed; everything outside it fades into darkness. The comparison is imperfect, but it captures something essential. Attention is limited, and wherever we direct it, we are choosing, whether we realise it or not, what our experience will consist of.

CHAPTER 2: THE GORILLA IN THE ROOM

In 1999, Daniel Simons and Christopher Chabris asked volunteers to watch a short film of people passing a basketball and to count the passes made by the team in white. Midway through, a person in a gorilla costume strolled into the middle of the scene, thumped their chest and walked off.

Roughly half of the viewers never noticed.

The phenomenon is called inattentional blindness, and it is both humbling and illuminating. We assume that we see whatever is in front of us, but in reality we see what we are looking for. When our attention is fully absorbed, even the most conspicuous event can pass unseen.

CHAPTER 3: THE MYTH OF MULTITASKING

Many of us take pride in juggling several tasks at once. The evidence suggests that we are fooling ourselves. For anything that demands real thought, the brain does not do two things simultaneously; it switches rapidly between them, and every switch carries a cost.

These costs are small in isolation, a fraction of a second here, a lost thread there, but they accumulate. Studies have found that people who habitually divide their attention across many streams of media are often worse, not better, at filtering out irrelevant information. Practice, it seems, does not make perfect; it makes us more easily distracted.

CHAPTER 4: RECLAIMING FOCUS

The good news is that attention can be trained. Researchers studying meditation have found that even brief, regular practice can improve people's ability to sustain focus and to notice when their minds have wandered, which, by some estimates, happens nearly half of our waking hours.

Simpler habits help too. Working on one task at a time, putting the phone in another room, and allowing for genuine breaks all protect our limited capacity from being frittered away.

The philosopher and psychologist William James observed that our experience is what we agree to attend to. In an age engineered to capture our gaze, deciding where to place it may be one of the most important choices we make, many times a day, every day.
        """.trimIndent()
}
