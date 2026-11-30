package app.fasaha.data

/** Built-in stories, part 1: history and science. Each has three chapters. */
internal object Stories1 {
    val all: List<BuiltInScript> by lazy {
        listOf(
            BuiltInScript("The Clock That Found the Sea", "History", CLOCK),
            BuiltInScript("The Map That Stopped a Plague", "History", MAP),
            BuiltInScript("The Press That Changed the World", "History", PRESS),
            BuiltInScript("The Road of Silk and Ideas", "History", SILK),
            BuiltInScript("The Library at the Edge of the World", "History", LIBRARY),
            BuiltInScript("Light From the Past", "Science", LIGHT),
            BuiltInScript("The Mould on the Plate", "Science", MOULD),
            BuiltInScript("The Clock in Every Cell", "Science", BODY_CLOCK),
            BuiltInScript("The Secret of the Double Helix", "Science", DNA),
            BuiltInScript("The Restless Ground", "Science", PLATES),
            BuiltInScript("The Mind That Sleeps", "Science", SLEEP),
        )
    }

    private val CLOCK =
        """
The Clock That Found the Sea
How a self-taught carpenter solved the greatest puzzle of the age of sail

[NARRATOR: steady and warm. The creak of timber and the sound of waves.]

CHAPTER 1: LOST ON THE OCEAN

For centuries, sailors could tell how far north or south they were with remarkable ease. They simply measured the height of the sun at noon, or of the Pole Star at night. But how far east or west they had travelled, their longitude, was another matter entirely. Out of sight of land, a captain was, in a very real sense, lost.

The consequences were often catastrophic. In 1707, a British fleet returning from the Mediterranean misjudged its position in thick fog and struck the rocks of the Isles of Scilly. Four warships were wrecked, and well over a thousand sailors drowned in a single night.

Shaken, the British Parliament passed the Longitude Act in 1714. It offered a prize of twenty thousand pounds, a fortune at the time, to anyone who could find a practical way to determine longitude at sea.

CHAPTER 2: A QUESTION OF TIME

In principle, the solution was elegant. The Earth turns fifteen degrees every hour. If a navigator knew the exact time at home port and compared it with local noon on board, the difference would reveal how far around the globe the ship had sailed.

The difficulty lay in keeping accurate time on a rolling, pitching ship, where temperature and humidity changed constantly. The finest pendulum clocks of the day were useless at sea. Most eminent scientists concluded that the answer lay in the stars, not in machinery.

John Harrison, a carpenter from Lincolnshire with no formal education, disagreed. Over more than four decades, he built a series of extraordinary timekeepers. Each was more ingenious than the last, filled with clever devices to compensate for heat, cold and motion.

CHAPTER 3: A SMALL WATCH, A GREAT TRIUMPH

His masterpiece, completed in 1759, was surprisingly modest in size: a large pocket watch, barely thirteen centimetres across. On a voyage to Jamaica, it lost only a few seconds after weeks at sea, a level of accuracy that astonished everyone who examined it.

Recognition, however, came grudgingly. The Board of Longitude, dominated by astronomers, kept moving the goalposts. Only when King George III himself intervened did Harrison, by then in his eighties, receive most of the money he was owed.

Today, his clocks are displayed at the Royal Observatory in Greenwich, still ticking. They are a quiet reminder that persistence and practical genius can sometimes succeed where the most celebrated minds have failed.
        """.trimIndent()

    private val MAP =
        """
The Map That Stopped a Plague
A London doctor, a deadly outbreak and the birth of modern epidemiology

[NARRATOR: measured and serious. Distant street noise of old London.]

CHAPTER 1: A CITY IN FEAR

In the late summer of 1854, cholera swept through the London district of Soho with terrifying speed. Within ten days, more than five hundred people had died. Families fled their homes, and the streets fell eerily silent.

At the time, most experts believed that diseases like cholera were spread by a miasma, a poisonous vapour rising from rotting matter. It was a plausible theory. London was filthy, and the stench in summer was overwhelming. If bad air caused illness, then the cure was to clear the air.

One physician, John Snow, was unconvinced. He had studied earlier outbreaks and suspected that cholera was carried not by air but by contaminated water.

CHAPTER 2: THE DOTS ON THE MAP

Snow set out to gather evidence, going from door to door and recording where each victim had lived. When he marked the deaths on a map of the neighbourhood, a striking pattern emerged. The cases clustered tightly around a single public water pump on Broad Street.

The exceptions were just as revealing. Workers at a nearby brewery, who drank beer rather than water, were largely spared. A woman who lived far away yet died of cholera turned out to have had water from Broad Street delivered to her house, because she liked its taste.

Snow presented his findings to the local authorities. Sceptical but alarmed, they agreed to remove the handle from the pump, making it impossible to use.

CHAPTER 3: A NEW WAY OF SEEING

The outbreak, which was already waning, came to an end. It was later discovered that the well had been contaminated by a cesspit only a few feet away, where a baby's soiled nappies had been washed.

Snow's ideas were not widely accepted in his lifetime, and he died only four years later. Yet his careful method of tracking where and among whom a disease occurs became the foundation of epidemiology, the science that guides public health to this day.

His story carries a lesson that reaches well beyond medicine. Sometimes the most powerful discoveries come not from a new instrument, but from patiently collecting the facts and having the courage to follow them wherever they lead.
        """.trimIndent()

    private val PRESS =
        """
The Press That Changed the World
How a goldsmith from Mainz made knowledge cheap

[NARRATOR: lively and confident. The rhythmic clank of a wooden press.]

CHAPTER 1: A WORLD OF SCARCE BOOKS

Before the middle of the fifteenth century, every book in Europe had to be copied by hand. A single Bible could occupy a skilled scribe for many months, and the finished volume was so valuable that libraries sometimes chained their books to the shelves.

Knowledge, as a result, was scarce and expensive. It belonged largely to monasteries, universities and the wealthy. For most people, the written word was something they might glimpse in church but would never own.

CHAPTER 2: THE GENIUS OF THE SMALL PIECE

Around 1440, a goldsmith in Mainz named Johannes Gutenberg began experimenting with a new approach. Printing itself was not new; carved wooden blocks had been used for centuries, and movable type had already been invented in China and Korea. Gutenberg's achievement was to combine several innovations into a system that was fast, durable and practical.

He devised a hand mould for casting individual metal letters quickly and identically, an alloy that melted easily yet held its shape, an oil-based ink that clung to metal, and a press adapted from those used to make wine. Each letter could be arranged, printed, and then reused, again and again.

Around 1455, his workshop completed the famous Gutenberg Bible. Its pages are so beautifully made that they still astonish visitors to the museums where surviving copies are kept.

CHAPTER 3: AN EXPLOSION OF IDEAS

The technology spread with remarkable speed. Within fifty years, printing presses were operating in hundreds of European towns, and millions of books had been produced. Prices fell dramatically, and reading began to spread beyond the elite.

The consequences were profound. Scientists could share their findings precisely, without the errors that crept into hand-copied texts. Reformers could spread their arguments faster than authorities could suppress them. Languages became more standardised as printers settled on common spellings.

It is no exaggeration to say that the modern world, with its science, its debates and its universal schooling, was set in motion by a few thousand small pieces of metal arranged in a wooden frame.
        """.trimIndent()

    private val SILK =
        """
The Road of Silk and Ideas
The ancient network that connected East and West

[NARRATOR: unhurried and evocative. Camel bells and desert wind.]

CHAPTER 1: NOT ONE ROAD BUT MANY

The phrase "Silk Road" conjures images of a single highway stretching across deserts and mountains from China to the Mediterranean. In reality, it was never one road at all. It was a vast, shifting web of routes, linking oasis towns, mountain passes and ports for roughly fifteen hundred years.

The name itself is surprisingly recent. It was popularised in the nineteenth century by a German geographer, Ferdinand von Richthofen. The merchants who actually travelled these routes would simply have spoken of the road to the next city.

Few traders ever made the whole journey. Goods passed from hand to hand, changing owners many times, and growing more expensive with every step.

CHAPTER 2: MORE THAN SILK

Silk was certainly prized. Roman aristocrats paid extravagant sums for the shimmering fabric, and its method of production remained a closely guarded secret for centuries. Yet silk was only one item among many. Spices, glass, horses, paper, porcelain and precious stones all moved along these routes.

Some of the most valuable cargo could not be weighed at all. Buddhism travelled from India into China and beyond. Islam spread across Central Asia. Techniques for making paper moved westward, eventually transforming learning in the Islamic world and later in Europe.

Mathematics, medicine and music were exchanged too, enriching every culture they touched.

CHAPTER 3: A DARKER PASSENGER

Not everything that travelled the routes was welcome. In the fourteenth century, the Black Death is widely believed to have spread along these same networks of trade, eventually killing a large share of the population of Europe and the Middle East.

Over time, sea routes became faster and cheaper, and the overland roads gradually declined. Yet their legacy endures. Many of the foods we eat, the faiths people follow and the ideas we take for granted reached us, at least in part, along the old paths of the caravans.

The Silk Road reminds us that globalisation is not a modern invention. People have always been connected, in ways both wonderful and dangerous, by their desire to trade, to learn and to explore.
        """.trimIndent()

    private val LIBRARY =
        """
The Library at the Edge of the World
The rise and slow fading of the great Library of Alexandria

[NARRATOR: reverent and a little wistful. The rustle of papyrus.]

CHAPTER 1: A CITY OF SCHOLARS

In the third century before the common era, the Egyptian city of Alexandria, founded by Alexander the Great, became one of the most ambitious centres of learning the world had ever seen. Its rulers, the Ptolemies, set out to gather every book worth reading under one roof.

Their methods were sometimes ruthless. According to one ancient account, ships arriving in the harbour were searched for scrolls. Any that were found were copied, and the library kept the originals, returning only the copies to their owners.

CHAPTER 2: THE MINDS IT NURTURED

The library was part of a larger institution, the Mouseion, where scholars were paid to study, write and debate. The results were extraordinary. Eratosthenes estimated the circumference of the Earth with surprising accuracy using nothing more than shadows and geometry. Scholars produced careful editions of Homer and translated texts from other languages into Greek.

It was, in effect, one of the world's first research universities: a place where knowledge was not merely stored but actively expanded.

CHAPTER 3: A SLOW DECLINE

Popular imagination holds that the library was destroyed in a single, dramatic fire. The truth appears to be both less cinematic and more sobering. Julius Caesar's forces did start a fire in the city in 48 BCE that may have destroyed some books. But the library's real decline seems to have been gradual, the result of political turmoil, shrinking funds and the persecution of scholars over several centuries.

By the time the ancient world gave way to the medieval one, the great collection had faded away, and much of what it held was lost forever.

Perhaps that is its most important lesson. Knowledge rarely vanishes in a single blaze. More often, it disappears quietly, through neglect, when a society stops valuing and protecting it.
        """.trimIndent()

    private val LIGHT =
        """
Light From the Past
Why every glance at the night sky is a journey back in time

[NARRATOR: soft and spacious. A low, shimmering drone.]

CHAPTER 1: THE SPEED OF LIGHT

Light is the fastest thing in the universe. It travels at almost three hundred thousand kilometres every second, fast enough to circle the Earth more than seven times in the blink of an eye. In everyday life, it seems to arrive instantly.

Across the immense distances of space, however, even light takes time. Sunlight takes about eight minutes to reach us. When you look at the Sun, you are seeing it not as it is, but as it was eight minutes ago.

CHAPTER 2: A SKY OF DIFFERENT AGES

The same is true of every star. The light from the nearest star beyond the Sun, Proxima Centauri, has been travelling for a little over four years. Light from many of the stars you can see with the naked eye set off hundreds or even thousands of years ago.

This means that the night sky is not a single snapshot. It is a collage of different moments, each star showing a portrait from a different era. Some of those stars may have changed dramatically since their light began its journey.

Astronomers use this to their advantage. By looking at galaxies billions of light-years away, they are effectively looking billions of years into the past, watching the young universe as it once was.

CHAPTER 3: THE OLDEST LIGHT OF ALL

The furthest back we can see is a faint glow that fills the entire sky, known as the cosmic microwave background. It was released roughly three hundred and eighty thousand years after the Big Bang, when the universe had cooled enough for light to travel freely for the first time.

In 1964, two American radio astronomers, Arno Penzias and Robert Wilson, detected a persistent hiss in their antenna that they could not explain. At first they suspected pigeon droppings. It turned out to be this ancient light, and their discovery earned them a Nobel Prize.

So the next time you step outside on a clear night, remember that you are not simply looking up. You are looking back, through the long corridors of time, at a universe that is still telling its story.
        """.trimIndent()

    private val MOULD =
        """
The Mould on the Plate
The accidental discovery of penicillin, and the long road to a cure

[NARRATOR: brisk and curious. The clink of laboratory glass.]

CHAPTER 1: A FORTUNATE MESS

In September 1928, the Scottish bacteriologist Alexander Fleming returned to his London laboratory after a summer holiday. Among the clutter on his bench were dishes of bacteria he had left behind. On one of them, a fluffy patch of mould had appeared, and around it, the bacteria had mysteriously vanished.

Many scientists would have thrown the contaminated dish away. Fleming, however, was intrigued. He identified the mould as a species of Penicillium and named the substance it produced penicillin.

CHAPTER 2: A DISCOVERY ALMOST FORGOTTEN

Fleming published his findings in 1929, but progress stalled. Penicillin was difficult to purify and unstable, and he struggled to produce it in useful quantities. For about a decade, the discovery attracted little attention.

The breakthrough came at Oxford University, where a team led by Howard Florey and Ernst Chain, with the vital help of the biochemist Norman Heatley, found ways to extract and concentrate the drug. In 1940, they showed that penicillin could protect infected mice. Soon afterwards, they tested it on human patients, with remarkable results.

CHAPTER 3: A MIRACLE AND A WARNING

During the Second World War, companies in the United States developed methods to produce penicillin on an industrial scale. By the time of the D-Day landings in 1944, it was available to treat wounded soldiers, saving countless lives. In 1945, Fleming, Florey and Chain shared the Nobel Prize.

Antibiotics transformed medicine. Infections that had once been death sentences became easily treatable. Yet in his Nobel lecture, Fleming offered a prescient warning: if the drug were misused, bacteria could become resistant to it.

That warning has proved all too accurate. Today, antibiotic resistance is one of the most serious threats to global health, a reminder that even our greatest gifts must be used wisely.
        """.trimIndent()

    private val BODY_CLOCK =
        """
The Clock in Every Cell
How our bodies keep time, and what happens when we ignore them

[NARRATOR: calm and gentle. The slow ticking of a clock.]

CHAPTER 1: A DAILY RHYTHM

Almost every living thing on Earth, from bacteria to blue whales, follows a daily rhythm. Plants open their leaves in the morning and fold them at night. Many animals become active at dawn or dusk. Humans grow sleepy in the evening and alert in the morning.

These patterns are called circadian rhythms, from the Latin for "about a day". Remarkably, they persist even without any clues from the outside world. In experiments where volunteers lived for weeks without daylight or clocks, they continued to sleep and wake on a cycle of roughly twenty-four hours.

CHAPTER 2: THE MOLECULES OF TIME

For a long time, how this internal clock worked was a mystery. The answer came from fruit flies. Three American scientists, Jeffrey Hall, Michael Rosbash and Michael Young, identified a gene that controls the daily rhythm and showed how it works.

The gene produces a protein that slowly builds up inside the cell during the night. When enough has accumulated, it switches off its own production. As the protein breaks down during the day, the gene switches on again, and the cycle repeats. In 2017, the three scientists were awarded the Nobel Prize for their discovery.

Similar clocks tick in almost every cell of the human body, coordinated by a master clock in the brain that is reset each day by light.

CHAPTER 3: OUT OF SYNC

When our habits clash with this internal timing, we feel it. Jet lag is the most familiar example: the body's clock is still set to the old time zone, and it takes several days to adjust.

People who work night shifts face a similar mismatch over much longer periods, and research has linked long-term shift work to a higher risk of various health problems. Even late nights spent staring at bright screens can delay the clock and make it harder to fall asleep.

The lesson is simple, if not always easy to follow. Morning light, regular sleep and darker evenings help keep our clocks in harmony. Our bodies, it turns out, have been keeping time far longer than any watch.
        """.trimIndent()

    private val DNA =
        """
The Secret of the Double Helix
The race to uncover the structure of life's code

[NARRATOR: focused and suspenseful. A quiet, pulsing beat.]

CHAPTER 1: A MOLECULE WITH A MESSAGE

By the early 1950s, scientists had strong evidence that DNA carried genetic information from one generation to the next. But nobody knew what the molecule looked like, and without its shape, it was impossible to understand how it could copy itself or store instructions.

Several teams were racing to find the answer. In London, at King's College, Rosalind Franklin was using X-rays to photograph DNA crystals with exceptional skill. In Cambridge, James Watson and Francis Crick were trying to build a model using wire and cardboard.

CHAPTER 2: PHOTOGRAPH 51

In 1952, Franklin and her student Raymond Gosling produced a strikingly clear X-ray image, later known as Photograph 51. Its distinctive X-shaped pattern strongly suggested a helix.

Early in 1953, without Franklin's knowledge, her colleague Maurice Wilkins showed the image to Watson. Crick also saw unpublished data from her work. These insights proved crucial. Within weeks, Watson and Crick built a model of two strands twisted around each other, like a spiral staircase, with pairs of chemical bases forming the steps.

The pairing was the key. Each base fitted only with its partner, so each strand could serve as a template for a new one. The structure explained, at a glance, how life could copy itself.

CHAPTER 3: CREDIT AND CONSEQUENCE

The model was published in April 1953, alongside papers by Franklin and Wilkins. In 1962, Watson, Crick and Wilkins received the Nobel Prize. Franklin had died four years earlier, at the age of thirty-seven, and the prize is never awarded after death.

Today, her contribution is widely recognised, and her story has become an important reminder of how credit in science is not always fairly shared.

The discovery itself opened the door to modern biology: genetic testing, forensic science, the mapping of the human genome, and medicines designed for individual patients. All of it rests on the elegant twist of a molecule first glimpsed in a grainy photograph.
        """.trimIndent()

    private val PLATES =
        """
The Restless Ground
How a mocked idea became the foundation of modern geology

[NARRATOR: deep and patient. The low rumble of the earth.]

CHAPTER 1: A JIGSAW PUZZLE

Look at a map of the world and you may notice something curious. The east coast of South America and the west coast of Africa fit together almost like pieces of a jigsaw puzzle. Many people had noticed this before, but in 1912 a German scientist named Alfred Wegener took the observation seriously.

He proposed that the continents had once been joined in a single giant landmass, which he called Pangaea, and had slowly drifted apart. He gathered evidence from many fields: matching rock formations, identical fossils of land animals on opposite sides of oceans, and traces of ancient glaciers in places that are now tropical.

CHAPTER 2: REJECTED AND RIDICULED

Most geologists dismissed the idea. Their objection was reasonable: Wegener could not explain what force could possibly push entire continents across the surface of the Earth. Without a mechanism, his theory seemed little more than fantasy.

Wegener died in 1930 on an expedition across the Greenland ice sheet, his idea still widely rejected. For decades afterwards, continental drift was regarded as a fringe theory.

CHAPTER 3: THE SEA FLOOR SPEAKS

The evidence that vindicated him came from the bottom of the ocean. After the Second World War, scientists mapping the sea floor discovered long mountain ranges running through the middle of the oceans. They found that new crust was forming along these ridges and spreading outwards, carrying the continents with it.

By the late 1960s, these findings had been brought together into the theory of plate tectonics. The Earth's surface, it turned out, is broken into enormous plates that move a few centimetres each year, about as fast as your fingernails grow.

The theory explains earthquakes, volcanoes and the rise of great mountain ranges like the Himalayas. And it stands as a powerful example of how a bold idea, once mocked, can be proved right when the evidence finally arrives.
        """.trimIndent()

    private val SLEEP =
        """
The Mind That Sleeps
What really happens in the hours we spend unconscious

[NARRATOR: hushed and soothing. Soft rain against a window.]

CHAPTER 1: A THIRD OF OUR LIVES

We spend roughly a third of our lives asleep. For much of history, this was seen as wasted time, a necessary interruption to the important business of being awake. Yet scientists now believe that sleep is one of the most active and essential things the brain does.

In the 1950s, researchers in Chicago noticed that sleepers' eyes darted rapidly beneath their eyelids at certain times of the night. They called this stage rapid eye movement, or REM, sleep. When people were woken during it, they usually reported vivid dreams.

CHAPTER 2: THE NIGHTLY CYCLE

We now know that sleep moves through a series of stages in cycles of about ninety minutes. In deep sleep, brain waves become slow and powerful, and the body carries out repairs. In REM sleep, the brain becomes almost as active as when we are awake, while most of the body's muscles are temporarily paralysed, which stops us acting out our dreams.

Both stages appear to play important roles in memory. During the night, the brain seems to replay and strengthen what we learned during the day, transferring it into long-term storage. Students who sleep after studying generally remember more than those who stay awake.

CHAPTER 3: CLEANING THE BRAIN

In 2013, research on mice suggested another remarkable function. During sleep, the spaces between brain cells appeared to widen, allowing fluid to flow through and wash away waste products that accumulate during the day. The finding is still being studied, but it hints that sleep may be, in part, a nightly cleaning cycle.

Losing sleep has consequences. Even one bad night can impair attention, mood and judgement. Over the long term, chronic sleep deprivation has been linked to a range of health problems.

So the next time you feel guilty about an early night, remember that sleep is not idleness. It is your brain doing some of its most important work.
        """.trimIndent()
}
