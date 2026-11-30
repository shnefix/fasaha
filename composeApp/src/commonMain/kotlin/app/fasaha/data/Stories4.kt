package app.fasaha.data

/**
 * Built-in stories, part 4: language, explorers, everyday inventions, ancient mysteries and
 * true crime. Each has three chapters.
 */
internal object Stories4 {
    val all: List<BuiltInScript> by lazy {
        listOf(
            BuiltInScript("The Stone That Spoke Three Languages", "Language", ROSETTA),
            BuiltInScript("The Dictionary That Took Nine Years", "Language", JOHNSON),
            BuiltInScript("How English Borrowed Its Words", "Language", BORROWED),
            BuiltInScript("The Ship Frozen in the Ice", "Explorers", ENDURANCE),
            BuiltInScript("The Race to the Bottom of the World", "Explorers", POLE),
            BuiltInScript("The Traveller Who Never Went Home", "Explorers", BATTUTA),
            BuiltInScript("The Chocolate Bar That Melted", "Everyday inventions", MICROWAVE),
            BuiltInScript("The War of the Currents", "Everyday inventions", CURRENTS),
            BuiltInScript("The Box That Shrank the World", "Everyday inventions", CONTAINER),
            BuiltInScript("The Computer From a Shipwreck", "Ancient mysteries", ANTIKYTHERA),
            BuiltInScript("The City Buried in a Day", "Ancient mysteries", POMPEII),
            BuiltInScript("The Builders of Stonehenge", "Ancient mysteries", STONEHENGE),
            BuiltInScript("The Autumn of Fear", "True crime", RIPPER),
            BuiltInScript("The Killer Who Asked About a Floppy Disk", "True crime", BTK),
            BuiltInScript("The Family Tree That Caught a Killer", "True crime", GOLDEN_STATE),
        )
    }

    private val ROSETTA =
        """
The Stone That Spoke Three Languages
How a broken slab of rock unlocked the writing of ancient Egypt

[NARRATOR: curious and unhurried. Wind over sand, the scratch of a pen.]

CHAPTER 1: A DISCOVERY IN THE MUD

In July 1799, French soldiers were rebuilding an old fort near the town of Rashid, which Europeans called Rosetta, in the Nile Delta. Among the rubble they found a dark grey slab of stone, covered on one side with writing.

The officer in charge, Pierre-François Bouchard, saw at once that it was unusual. The text was written in three different scripts: Egyptian hieroglyphs at the top, a flowing everyday Egyptian script called Demotic in the middle, and ancient Greek at the bottom.

CHAPTER 2: THE SAME MESSAGE, THREE TIMES

Scholars could read Greek easily, and it revealed what the stone was: a decree issued by priests in 196 BC, honouring the young king Ptolemy the Fifth. If the three texts said the same thing, then the Greek could act as a key to the other two.

After the French were defeated in Egypt, the stone passed to the British under the terms of surrender, and in 1802 it went on display in the British Museum, where it remains. Copies of the inscription spread across Europe, and a race to decipher it began.

CHAPTER 3: "I'VE GOT IT!"

The English scholar Thomas Young made important progress, showing that the oval rings in the hieroglyphs, called cartouches, contained royal names. But the breakthrough belonged to a young Frenchman, Jean-François Champollion, who knew Coptic, the late descendant of the Egyptian language.

Champollion realised that hieroglyphs were not just pictures of ideas: many of them stood for sounds. In 1822 he rushed into his brother's office, the story goes, cried "I've got it!" and fainted. After fourteen centuries of silence, the voices of ancient Egypt could be heard again.
        """.trimIndent()

    private val JOHNSON =
        """
The Dictionary That Took Nine Years
Samuel Johnson and the book that tried to hold the English language

[NARRATOR: witty and warm. A candlelit study, the rustle of paper.]

CHAPTER 1: A BOLD PROMISE

In 1746, a group of London booksellers asked a struggling writer named Samuel Johnson to do something remarkable: to write a dictionary of the entire English language. In France, forty members of the national Academy had spent decades on their own dictionary. Johnson promised to finish his in three years.

He joked that if forty Frenchmen needed forty years, then one Englishman needing three was about the right proportion.

CHAPTER 2: WORDS AND QUOTATIONS

In the end, the work took about nine years. Johnson worked from a house near Fleet Street with six assistants, who copied out passages he had marked in books by great writers. His real innovation was to show how each word was actually used, with more than a hundred thousand quotations from authors such as Shakespeare and Milton.

When it was published in 1755, the dictionary defined around forty-two thousand words. It was enormous, heavy and expensive, and it quickly became the authority on English for over a century.

CHAPTER 3: A HARMLESS DRUDGE

Johnson's personality shines through the definitions. He described a lexicographer, a writer of dictionaries, as "a harmless drudge". He defined oats as a grain which in England is given to horses, but which in Scotland supports the people, a joke his Scottish friends never forgot.

Johnson knew no dictionary could freeze a living language. Words would keep changing, he wrote, and that was not a failure but simply the nature of speech. Every modern dictionary still follows the path he walked.
        """.trimIndent()

    private val BORROWED =
        """
How English Borrowed Its Words
Vikings, Normans and traders, and the words they left behind

[NARRATOR: playful and lively. A busy harbour, voices in many languages.]

CHAPTER 1: GIFTS FROM THE VIKINGS

English began as the language of Germanic tribes who settled in Britain around fifteen hundred years ago. Then came the Vikings. They raided and later settled across the north and east of England, and their language, Old Norse, mixed with English.

Many of the words we use every day came from them: sky, egg, knife, skin and even they. The word window comes from an Old Norse phrase meaning "wind eye", a hole in the wall to let out smoke and let in air.

CHAPTER 2: COWS IN THE FIELD, BEEF ON THE TABLE

In 1066, the Normans conquered England, and for centuries the ruling class spoke French. This left a curious mark on the language. The animals in the fields kept their English names, cow, pig and sheep, because the farmers who looked after them were English.

But the meat served at the lord's table took French names: beef, pork and mutton. Thousands of French words entered English, especially for law, government, food and fashion.

CHAPTER 3: A LANGUAGE OF THE WORLD

As English speakers travelled and traded across the globe, the borrowing never stopped. Shampoo came from Hindi, tea from Chinese, coffee from Arabic by way of Turkish, safari from Swahili, and robot from Czech. Even ketchup began as a fish sauce in southern China.

That is why English spelling is so strange: it carries the history of every people it met. Each time you speak it, you are using a language built from countless other languages.
        """.trimIndent()

    private val ENDURANCE =
        """
The Ship Frozen in the Ice
Ernest Shackleton and the most famous survival story of the polar age

[NARRATOR: calm and resolute. Creaking ice, a howling wind.]

CHAPTER 1: TRAPPED

In 1914, the explorer Ernest Shackleton sailed for Antarctica with a bold plan: to cross the whole frozen continent on foot. His ship was called Endurance. But in January 1915, before the men could even land, the sea around them froze solid.

For ten months the ship drifted with the pack ice. Slowly the pressure squeezed her timbers until, in November, Endurance was crushed and sank. Twenty-eight men were left camping on the floating ice, more than a thousand miles from any help.

CHAPTER 2: THE OPEN BOAT

When the ice began to break up, the men took to three small lifeboats and reached a bleak, uninhabited place called Elephant Island. No ship would ever look for them there.

So Shackleton chose five men and set out in a lifeboat called the James Caird, across some of the roughest ocean on Earth. For sixteen days they sailed through storms, soaked and freezing, with the captain, Frank Worsley, navigating by the sun on the rare moments it appeared. Against all odds, they reached the island of South Georgia.

CHAPTER 3: EVERY MAN CAME HOME

They had landed on the wrong side of the island. Shackleton and two companions crossed its unmapped mountains and glaciers, walking for thirty-six hours without rest, until they heard the whistle of a whaling station.

It took four attempts to reach Elephant Island through the ice. In August 1916, a small Chilean ship finally arrived, and every one of the men left there was alive. In 2022, the wreck of Endurance was found on the seabed, three kilometres down, still remarkably intact.
        """.trimIndent()

    private val POLE =
        """
The Race to the Bottom of the World
Roald Amundsen, Robert Falcon Scott and the South Pole

[NARRATOR: steady and sombre. Snow blowing across an endless plain.]

CHAPTER 1: TWO EXPEDITIONS

In 1910, two expeditions set out to be the first to reach the South Pole. The British team was led by Robert Falcon Scott, a naval officer. The Norwegian team was led by Roald Amundsen, who had spent years learning from Arctic peoples how to travel and survive on the ice.

Their methods were very different. Amundsen relied almost entirely on dogs and skis. Scott used a mix of motor sledges, ponies, dogs and, in the end, men pulling their own sledges.

CHAPTER 2: THE TENT AT THE POLE

Amundsen's team moved fast and efficiently, and on the fourteenth of December 1911 they reached the Pole. They left a tent there, with a Norwegian flag and a letter.

Scott's party of five arrived more than a month later, on the seventeenth of January 1912, exhausted from hauling their sledges. When they saw the flag, they knew they had lost. "Great God! This is an awful place," Scott wrote in his diary.

CHAPTER 3: THE LONG WALK BACK

The return journey became a tragedy. The weather was unusually cold, food and fuel ran short, and the men grew weaker each day. One of them, Lawrence Oates, badly frostbitten, walked out of the tent into a blizzard, saying he was going outside and might be some time.

The last three men died in their tent, only about eleven miles from a store of supplies. Their bodies, and Scott's diary, were found eight months later. Amundsen won the race, but Scott's story of courage became one of the most famous in the history of exploration.
        """.trimIndent()

    private val BATTUTA =
        """
The Traveller Who Never Went Home
Ibn Battuta and a journey across the medieval world

[NARRATOR: warm and wondering. Camel bells, a marketplace at dusk.]

CHAPTER 1: A PILGRIM SETS OUT

In 1325, a young man of twenty-one left his home in Tangier, in Morocco, to make the pilgrimage to Mecca. His name was Ibn Battuta, and he expected to be away for perhaps a year and a half.

Instead, he travelled for almost thirty years. By the time he finished, he had covered roughly seventy-five thousand miles, further than any known traveller before the age of steam.

CHAPTER 2: JUDGE, ENVOY AND ADVENTURER

Ibn Battuta had trained as a judge in Islamic law, and this skill opened doors across the Muslim world. He crossed Egypt, Syria, Persia and Arabia, sailed along the coast of East Africa, and journeyed through Central Asia to India.

In Delhi, the powerful and unpredictable sultan made him a judge and later sent him as an ambassador to China. On the way he was shipwrecked, robbed and nearly killed, and spent time in the Maldives, where he married and served as a judge once more.

CHAPTER 3: THE BOOK OF TRAVELS

After visiting China, he finally returned to Morocco, then set off again, crossing the Sahara to the empire of Mali, famous for its wealth in gold.

When his travels ended, the sultan of Morocco asked him to tell his story to a scholar, who wrote it down. The book, known simply as the Rihla, meaning "the journey", is full of vivid details about the people, food and customs of the fourteenth-century world. It remains one of the greatest travel books ever written.
        """.trimIndent()

    private val MICROWAVE =
        """
The Chocolate Bar That Melted
How a radar engineer discovered a new way to cook

[NARRATOR: light and amused. A humming laboratory, a soft pop.]

CHAPTER 1: A STICKY POCKET

In 1945, an engineer named Percy Spencer was working for the American company Raytheon. During the Second World War, Raytheon built magnetrons, the devices that produce the microwaves used in radar.

One day, Spencer was standing near a working magnetron when he noticed something odd. The chocolate bar in his pocket had melted. Other people had felt warmth near radar equipment, but Spencer was curious enough to find out why.

CHAPTER 2: POPCORN AND AN EGG

He tried an experiment. He placed some popcorn kernels near the magnetron, and they began to pop around the laboratory. Then he tried an egg, which, according to the story, exploded in the face of a colleague.

Spencer realised that microwaves make the water molecules inside food vibrate rapidly, and this movement creates heat. The food is warmed from the inside, rather than by flames or hot air from outside.

CHAPTER 3: FROM GIANT TO KITCHEN

In 1947, Raytheon sold the first microwave oven. It was called the Radarange, and it was nearly as tall as a person and weighed about as much as a small piano. It cost thousands of dollars and was used mostly in restaurants, ships and railway carriages.

It took another twenty years for smaller, cheaper models to fit on a kitchen counter. Today, hundreds of millions of homes have one, all thanks to an engineer who wondered why his chocolate had melted.
        """.trimIndent()

    private val CURRENTS =
        """
The War of the Currents
Edison, Tesla, Westinghouse and the battle to light the world

[NARRATOR: dramatic and brisk. The crackle of electricity.]

CHAPTER 1: EDISON'S DIRECT CURRENT

In 1882, Thomas Edison opened the Pearl Street Station in New York, one of the first power stations in the world. It sent direct current, or DC, through wires to light the homes and offices around it.

But direct current had a serious weakness. It could not travel far without losing its power, so a city lit by DC would need a power station every mile or so.

CHAPTER 2: TESLA AND WESTINGHOUSE

A brilliant Serbian-born inventor, Nikola Tesla, had a better idea: alternating current, or AC, which changes direction many times a second. Using devices called transformers, AC could be sent at high voltage across long distances and then reduced to a safe level for homes.

The businessman George Westinghouse bought Tesla's patents. Edison, who had invested heavily in DC, fought back with a public campaign warning that AC was deadly. His supporters staged frightening demonstrations, and AC was even used in the first electric chair in 1890.

CHAPTER 3: THE LIGHTS OF NIAGARA

The turning point came in 1893, when Westinghouse won the contract to light the World's Fair in Chicago. Around a hundred thousand lamps glowed with alternating current, amazing millions of visitors.

Soon after, Westinghouse built a great power plant at Niagara Falls, and in 1896 its electricity reached the city of Buffalo, more than twenty miles away. The war was over. Almost every power socket in the world today delivers alternating current.
        """.trimIndent()

    private val CONTAINER =
        """
The Box That Shrank the World
Malcom McLean and the humble shipping container

[NARRATOR: practical and engaged. Gulls, cranes and the clang of steel.]

CHAPTER 1: A TRUCK DRIVER WAITS

In the 1930s, a young truck driver from North Carolina named Malcom McLean spent hours waiting at a port while workers unloaded his cargo by hand. Every sack, barrel and crate was lifted separately from the truck and carried on to the ship.

It was slow, expensive and easy for goods to be damaged or stolen. McLean wondered why the whole trailer could not simply be lifted on to the ship.

CHAPTER 2: THE FIRST VOYAGE

Twenty years later, McLean had built one of the largest trucking companies in America, and he decided to test his idea. In April 1956, an old tanker called the Ideal X sailed from Newark, New Jersey, to Houston, Texas, carrying fifty-eight metal boxes on its deck.

The savings were enormous. Loading loose cargo cost more than five dollars a ton; loading containers cost only a few cents.

CHAPTER 3: ONE BOX FOR EVERYTHING

For the system to work everywhere, containers needed to be the same size, so that any crane, ship, train or truck could handle them. In the 1960s, international standards were agreed, and McLean shared his designs so that others could use them.

Today, millions of containers cross the oceans every year, carrying everything from bananas to laptops. Because shipping became so cheap, factories could be on one side of the world and shoppers on the other. A simple steel box quietly made the global economy possible.
        """.trimIndent()

    private val ANTIKYTHERA =
        """
The Computer From a Shipwreck
The Antikythera mechanism, a machine two thousand years ahead of its time

[NARRATOR: hushed and intrigued. Waves above, then the silence of the deep.]

CHAPTER 1: TREASURE ON THE SEABED

In 1900, a group of sponge divers sheltering from a storm near the Greek island of Antikythera discovered an ancient shipwreck. Over the following months they recovered bronze statues, glassware and pottery from a Roman-era ship that had sunk around 70 BC.

Among the finds were a few shapeless lumps of corroded bronze and wood. At first, nobody paid them much attention.

CHAPTER 2: A GEAR WHEEL

In 1902, the archaeologist Valerios Stais noticed something extraordinary in one of the lumps: a gear wheel. Ancient machines with precise gears were thought not to exist, and many experts doubted the object could really be so old.

In the twentieth century, the physicist Derek de Solla Price studied the fragments with X-rays and argued that they formed a calculating device. Since 2005, detailed scans have revealed at least thirty bronze gears and thousands of tiny inscriptions inside.

CHAPTER 3: THE UNIVERSE IN A BOX

The mechanism was a kind of analogue computer. Turning a handle moved dials that showed the positions of the sun and moon, the phases of the moon, and the dates of future eclipses. It even tracked the four-year cycle of the ancient Olympic Games.

Nothing as complex is known again for more than a thousand years, until the astronomical clocks of medieval Europe. Who built it, and how many others existed, remains one of archaeology's great mysteries.
        """.trimIndent()

    private val POMPEII =
        """
The City Buried in a Day
Vesuvius, Pompeii and a moment frozen in time

[NARRATOR: quiet and reverent. Distant rumbling, then stillness.]

CHAPTER 1: A BUSY ROMAN TOWN

In AD 79, Pompeii was a prosperous town in southern Italy, near the Bay of Naples. It had bakeries, bars, temples, an amphitheatre and grand houses decorated with colourful paintings. Above it rose Mount Vesuvius, covered in vineyards. Few people knew it was a volcano.

CHAPTER 2: THE ERUPTION

Then Vesuvius exploded. A huge column of ash and pumice rose high into the sky and began to fall on the town like hail. Many people fled; others sheltered in their homes. The next morning, avalanches of superheated gas and ash, called pyroclastic flows, swept down the mountain and buried Pompeii and its neighbour Herculaneum.

A young Roman named Pliny the Younger watched from across the bay. His letters describing the eruption are the only eyewitness account to survive. His uncle, Pliny the Elder, sailed towards the danger to help with a rescue and died on the shore.

CHAPTER 3: FROZEN IN ASH

For more than sixteen centuries, Pompeii lay hidden. Organised excavations began in 1748, and they continue today. In the nineteenth century, the archaeologist Giuseppe Fiorelli noticed hollow spaces in the hardened ash, left where bodies had decayed. By pouring plaster into them, he recovered the shapes of the people in their final moments.

Today, visitors can walk along Pompeii's streets, past shops, kitchens and graffiti written by ordinary Romans. A disaster that destroyed a town also preserved a whole way of life.
        """.trimIndent()

    private val STONEHENGE =
        """
The Builders of Stonehenge
Who raised the great stones, and how did they do it?

[NARRATOR: thoughtful and atmospheric. Wind across a wide plain at dawn.]

CHAPTER 1: A MONUMENT IN STAGES

Stonehenge stands on Salisbury Plain in southern England. It was not built all at once. The first monument, around 3000 BC, was a circular ditch and bank. Over the following centuries, the builders added and rearranged stones, and the great circle we recognise today was raised around 2500 BC.

CHAPTER 2: STONES FROM FAR AWAY

The largest stones, called sarsens, weigh as much as twenty-five tonnes each. Scientific tests suggest most came from an area about twenty-five kilometres to the north. Even more surprising are the smaller bluestones, which were brought from the Preseli Hills in Wales, roughly two hundred and forty kilometres away.

Nobody knows exactly how they were moved. Most archaeologists think teams of people dragged them on wooden sledges, perhaps over rollers or greased tracks, in a feat of planning and cooperation.

CHAPTER 3: A PLACE OF GATHERING

Stonehenge is aligned with the sun. On the longest day of summer, the sun rises in line with its main axis; on the shortest day of winter, it sets in line on the other side. This suggests it was a place for ceremonies marking the turning of the year.

Nearby, archaeologists found the remains of a large settlement, where thousands of pig bones show that people held great midwinter feasts. Stonehenge was not built by giants or wizards, but by farming communities who came together to create something lasting.
        """.trimIndent()

    private val RIPPER =
        """
The Autumn of Fear
The Whitechapel murders of 1888 and the hunt that changed policing

[NARRATOR: low and measured. Gas lamps, fog and footsteps on cobblestones.]

CHAPTER 1: A DISTRICT IN THE SHADOWS

In 1888, Whitechapel, in the East End of London, was one of the poorest places in the British Empire. Families crowded into single rooms, and many women survived any way they could. Between August and November of that year, at least five women were murdered there by an unknown killer.

Their names deserve to be remembered: Mary Ann Nichols, Annie Chapman, Elizabeth Stride, Catherine Eddowes and Mary Jane Kelly.

CHAPTER 2: A NAME FROM A LETTER

The police faced an almost impossible task. There were no fingerprints in use, no photographs of suspects, and no way to test blood. Officers questioned thousands of people and searched lodging houses, while local residents formed their own vigilance committees to patrol the streets.

Newspapers, now cheap and widely read, turned the case into a sensation. A letter signed "Jack the Ripper" was sent to a news agency, and although it was probably written by a journalist, the name spread around the world.

CHAPTER 3: THE CASE THAT WAS NEVER SOLVED

The killer was never caught. The head of the Metropolitan Police resigned amid fierce criticism, and the public demanded better policing and better conditions in the East End.

The case marked the start of something new: mass media coverage of crime, and the early idea of profiling an offender from the evidence. More than a century later, hundreds of suspects have been proposed, but none has been proven. The most important lesson may be about the victims, women whose poverty left them unprotected.
        """.trimIndent()

    private val BTK =
        """
The Killer Who Asked About a Floppy Disk
How a hidden trace in a computer file ended a thirty-year mystery

[NARRATOR: tense and careful. A ticking clock, rain against a window.]

CHAPTER 1: A CITY ON EDGE

From 1974 to 1991, a killer murdered ten people in and around Wichita, Kansas. He sent taunting letters to the police and local newspapers, giving himself a name based on his methods, which the press shortened to BTK.

Then the letters stopped. Years passed, and many people assumed the killer had died or moved away. The case went cold.

CHAPTER 2: THE RETURN

In 2004, on the thirtieth anniversary of his first crimes, the killer began writing again. He sent puzzles, documents and packages to the media, apparently enjoying the attention. Detectives realised he wanted to communicate, and they decided to use that against him.

He asked the police a question: if he sent his messages on a computer floppy disk, could it be traced? The police replied through a newspaper advertisement, as he had asked, and told him it could not.

CHAPTER 3: THE HIDDEN CLUE

In February 2005, a floppy disk arrived at a local television station. Police examined the file's hidden information, called metadata. It showed the document had last been saved by someone named "Dennis" and was linked to a local Lutheran church.

A quick search led to Dennis Rader, the president of the church council, a married father and local official. DNA evidence confirmed the link, and he was arrested. He pleaded guilty and was sentenced to ten consecutive life sentences. His arrogance, and one small file, had ended a thirty-year hunt.
        """.trimIndent()

    private val GOLDEN_STATE =
        """
The Family Tree That Caught a Killer
The Golden State Killer and a new kind of detective work

[NARRATOR: focused and quietly determined. Keyboards clicking late at night.]

CHAPTER 1: A DECADE OF TERROR

Between 1974 and 1986, a series of violent crimes spread fear across California. The offender committed dozens of burglaries and attacks and at least thirteen murders, and he was never identified. Different police forces gave him different names, and for years nobody was sure the crimes were connected.

Eventually, DNA testing proved that a single man was responsible. The writer Michelle McNamara, who investigated the case for years, called him the Golden State Killer, and her book brought it back to public attention.

CHAPTER 2: A NEW IDEA

The police had the killer's DNA, but it matched nobody in criminal databases. Then investigators, including the detective Paul Holes and the genealogist Barbara Rae-Venter, tried something new.

They uploaded the DNA profile to a public genealogy website, where people share their DNA to find relatives. It matched distant cousins of the killer. By building family trees going back generations, the team narrowed the search to a handful of men of the right age who had lived in the right places.

CHAPTER 3: CAUGHT AT LAST

One name stood out: Joseph James DeAngelo, a seventy-two-year-old former police officer. Detectives secretly collected his DNA from the door handle of his car and from a discarded tissue. It matched.

He was arrested in April 2018, more than forty years after the first crimes. In 2020 he pleaded guilty and was sentenced to life in prison without parole. The method used to catch him, genetic genealogy, has since helped to solve hundreds of cold cases, though it has also raised important questions about privacy.
        """.trimIndent()
}
