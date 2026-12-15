/**
 * "Is it safe?" foods. UI-first sample list from widely published vet guidance, vet review pending.
 * Names include Hindi and Kannada words people use at home. Replaced by GET /api/v1/foods.
 */
export type Verdict = 'SAFE' | 'CAUTION' | 'TOXIC'

export type Food = {
  slug: string
  name: string
  aliases: string[]
  verdict: Verdict
  why: string
  symptoms: string | null
  /** A first aid guide to open when it was eaten. */
  guide: string | null
}

const toxic = (
  slug: string,
  name: string,
  aliases: string[],
  why: string,
  symptoms: string,
): Food => ({
  slug,
  name,
  aliases,
  verdict: 'TOXIC',
  why,
  symptoms,
  guide: 'poisoning',
})
const caution = (slug: string, name: string, aliases: string[], why: string): Food => ({
  slug,
  name,
  aliases,
  verdict: 'CAUTION',
  why,
  symptoms: null,
  guide: null,
})
const safe = (slug: string, name: string, aliases: string[], why: string): Food => ({
  slug,
  name,
  aliases,
  verdict: 'SAFE',
  why,
  symptoms: null,
  guide: null,
})

export const FOODS: Food[] = [
  toxic(
    'chocolate',
    'Chocolate',
    ['cocoa', 'brownie', 'dairy milk'],
    'Has theobromine, which dogs cannot break down. Dark chocolate is the worst.',
    'Vomiting, restlessness, fast heartbeat, fits.',
  ),
  toxic(
    'grapes',
    'Grapes and raisins',
    ['angoor', 'drakshi', 'kishmish', 'ona drakshi', 'raisins'],
    'Can cause sudden kidney failure, even in small amounts.',
    'Vomiting, not eating, weakness, little or no urine.',
  ),
  toxic(
    'onion',
    'Onion',
    ['pyaaz', 'eerulli', 'kanda'],
    'Damages red blood cells, raw or cooked, including in gravy.',
    'Weakness, pale gums, red urine, a few days later.',
  ),
  toxic(
    'garlic',
    'Garlic',
    ['lehsun', 'bellulli'],
    'Like onion, damages red blood cells. Stronger than onion.',
    'Weakness, pale gums, red urine.',
  ),
  toxic(
    'xylitol',
    'Sugar-free gum and sweets (xylitol)',
    ['chewing gum', 'sugar free', 'xylitol', 'birch sugar'],
    'Xylitol drops blood sugar fast and can harm the liver.',
    'Vomiting, wobbling, fits, within 30 minutes.',
  ),
  toxic(
    'alcohol',
    'Alcohol',
    ['beer', 'daaru'],
    'Even a little can poison a dog.',
    'Wobbling, vomiting, slow breathing.',
  ),
  toxic(
    'tea-coffee',
    'Tea and coffee',
    ['chai', 'kaapi', 'caffeine', 'energy drink'],
    'Caffeine overworks the heart and nerves.',
    'Restlessness, fast heartbeat, trembling.',
  ),
  toxic(
    'areca',
    'Areca nut and paan',
    ['supari', 'adike', 'paan', 'gutka'],
    'Areca nut and tobacco are poisonous to dogs.',
    'Drooling, vomiting, shaking.',
  ),
  toxic(
    'macadamia',
    'Macadamia nuts',
    [],
    'Cause weakness and fever in dogs.',
    'Weak back legs, trembling, fever.',
  ),
  toxic(
    'cooked-bones',
    'Cooked bones',
    ['haddi', 'chicken bones', 'mutton bones'],
    'Cooked bones splinter and can tear the gut or choke.',
    'Choking, vomiting, constipation, blood in stool.',
  ),
  caution(
    'avocado',
    'Avocado (butter fruit)',
    ['butter fruit'],
    'The skin, leaves and stone are risky; the flesh is fatty. Better avoided.',
  ),
  caution(
    'milk',
    'Milk',
    ['doodh', 'haalu'],
    'Many adult dogs cannot digest milk well and get loose motions.',
  ),
  caution(
    'curd',
    'Curd',
    ['dahi', 'mosaru', 'yogurt'],
    'Plain curd in small amounts suits most dogs. Never sweetened or flavoured.',
  ),
  caution(
    'paneer',
    'Paneer and cheese',
    ['cheese'],
    'Fatty and salty. A small piece as a treat only.',
  ),
  caution(
    'chapati',
    'Chapati and roti',
    ['roti', 'phulka'],
    'Plain is fine in small amounts. Not with ghee, butter or salt every day.',
  ),
  caution(
    'spicy',
    'Spicy or salty food',
    ['curry', 'masala', 'biryani', 'namkeen', 'chips'],
    'Upsets the stomach; gravies often have onion and garlic.',
  ),
  caution(
    'sweets',
    'Sweets and mithai',
    ['mithai', 'laddoo', 'jaggery', 'gud', 'bella'],
    'Sugar and ghee upset the stomach and cause weight gain. Some have raisins or xylitol.',
  ),
  caution(
    'coconut',
    'Coconut',
    ['nariyal', 'tengu', 'kobbari'],
    'A little fresh coconut is fine. Too much is fatty. Not the shell.',
  ),
  caution(
    'peanut-butter',
    'Peanut butter',
    [],
    'Fine in small amounts only if the label has no xylitol and no added salt.',
  ),
  caution(
    'jackfruit',
    'Jackfruit',
    ['kathal', 'halasina hannu'],
    'A little of the flesh is fine. Never the seeds or skin.',
  ),
  caution(
    'biscuits',
    'Biscuits for people',
    ['parle', 'marie', 'cookies'],
    'Sugary and salty. Use dog treats instead.',
  ),
  safe(
    'rice',
    'Rice, plain',
    ['chawal', 'akki', 'anna'],
    'Plain boiled rice is easy on the stomach.',
  ),
  safe('egg', 'Egg, cooked', ['anda', 'motte'], 'Good protein. Always cooked, never raw.'),
  safe(
    'chicken',
    'Chicken, cooked and boneless',
    ['murgi', 'koli'],
    'Plain boiled chicken without bones, skin or masala.',
  ),
  safe(
    'fish',
    'Fish, cooked and boneless',
    ['machli', 'meenu'],
    'Cooked, plain, with every bone removed.',
  ),
  safe(
    'pumpkin',
    'Pumpkin, cooked',
    ['kaddu', 'kumbalakayi'],
    'Plain cooked pumpkin helps digestion.',
  ),
  safe('carrot', 'Carrot', ['gajar'], 'Raw or cooked. A good low-calorie treat.'),
  safe('cucumber', 'Cucumber', ['kheera', 'southekayi'], 'Watery and cooling. Good on hot days.'),
  safe(
    'banana',
    'Banana',
    ['kela', 'baalehannu'],
    'A few slices as a treat. Sugary, so not too much.',
  ),
  safe('apple', 'Apple, without seeds', ['seb', 'sebu'], 'Remove the core and seeds.'),
  safe(
    'watermelon',
    'Watermelon, without seeds or rind',
    ['tarbooz', 'kallangadi'],
    'Refreshing in summer. No seeds, no rind.',
  ),
  safe('papaya', 'Papaya, without seeds', ['papita', 'parangi hannu'], 'Ripe flesh only.'),
  safe(
    'mango',
    'Mango, without the stone',
    ['aam', 'maavinahannu'],
    'Ripe flesh in small amounts. The stone can choke.',
  ),
]

export async function loadFoods(): Promise<Food[]> {
  return FOODS
}

/** Foods whose name or a local name starts a word with what was typed. */
export function findFoods(foods: Food[], words: string): Food[] {
  const term = words.trim().toLowerCase()
  if (!term) return []
  return foods.filter((food) =>
    [food.name, ...food.aliases].some(
      (name) =>
        name
          .toLowerCase()
          .split(/[\s(),-]+/)
          .some((word) => word.startsWith(term)) || name.toLowerCase().startsWith(term),
    ),
  )
}
