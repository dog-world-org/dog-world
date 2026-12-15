/**
 * First aid guides. UI-first sample text, written from common vet guidance and NOT yet reviewed by a
 * vet: every page shows "Vet review pending" until a reviewer and date are set (Phase1.md PENDING 16).
 * Replaced by GET /api/v1/articles?kind=FIRST_AID when the article table holds them.
 */
export type Guide = {
  slug: string
  title: string
  /** Searchable words a worried person might type, in English and common Indian words. */
  signs: string[]
  summary: string
  urgent: boolean
  redFlags: string[]
  steps: string[]
  donts: string[]
  canWait: string
  reviewer: { name: string; registrationNo: string } | null
  reviewedAt: string | null
}

export const GUIDES: Guide[] = [
  {
    slug: 'poisoning',
    title: 'Poisoning',
    signs: [
      'ate something',
      'rat poison',
      'chocolate',
      'grapes',
      'medicine',
      'vomiting',
      'trembling',
      'zeher',
    ],
    summary:
      'Your dog ate, licked or drank something harmful: rat or snail poison, chocolate, grapes, human medicines, cleaning products.',
    urgent: true,
    redFlags: [
      'Vomiting blood, or blood in the stool',
      'Shaking, fits or collapse',
      'Pale or yellow gums',
      'Struggling to breathe',
    ],
    steps: [
      'Move your dog away from what they ate. Keep the packet, label or a sample.',
      'Call a vet now. Say what was eaten, roughly how much, when, and your dog’s weight.',
      'Do what the vet tells you on the phone, then go. Take the packet with you.',
    ],
    donts: [
      'Do not make your dog vomit unless a vet tells you to. Some poisons burn again on the way up.',
      'Do not give milk, oil, salt water or home remedies.',
      'Do not wait for signs. Rat poison can take 2 to 5 days to show.',
    ],
    canWait: 'It cannot wait. Call a vet even if your dog seems fine.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'road-accident',
    title: 'Hit by a vehicle',
    signs: [
      'accident',
      'hit by car',
      'bike',
      'limping',
      'cannot walk',
      'bleeding',
      'injured street dog',
    ],
    summary: 'A dog hit by a car, bike or auto may be hurt inside even if it walks away.',
    urgent: true,
    redFlags: [
      'Cannot stand or drags the back legs',
      'Heavy bleeding',
      'Fast, hard breathing',
      'Pale gums',
      'Not responding',
    ],
    steps: [
      'Make yourself safe from traffic first. Turn on hazard lights or ask someone to stop traffic.',
      'Move slowly and speak softly. A hurt dog may bite out of fear: drape a cloth over the head, leaving the nose free.',
      'Slide a board, mat or blanket under the dog, keeping the back and neck straight, and lift it like a stretcher.',
      'Press a clean cloth on any bleeding.',
      'Call a rescue group or 24x7 vet and take the dog there.',
    ],
    donts: [
      'Do not lift the dog by the legs or let the neck and back bend.',
      'Do not give food or water. The dog may need an operation.',
      'Do not tie the mouth shut if the dog is vomiting or struggling to breathe.',
    ],
    canWait: 'It cannot wait, even if the dog walks away. Bleeding inside does not show.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'heatstroke',
    title: 'Heatstroke',
    signs: ['panting', 'hot', 'summer', 'collapsed in sun', 'drooling', 'heat'],
    summary:
      'Too hot to cool down: after a walk in the sun, a closed car or a hot terrace. Flat-faced and thick-coated dogs are most at risk.',
    urgent: true,
    redFlags: [
      'Panting that does not slow down',
      'Thick drool',
      'Bright red or very pale gums',
      'Vomiting or wobbling',
      'Collapse',
    ],
    steps: [
      'Move your dog into shade or a cool room with a fan.',
      'Pour cool, not ice-cold, water over the body, mostly the belly, armpits and paws. Keep fanning.',
      'Offer small sips of water if your dog is awake and can swallow.',
      'Go to a vet even if your dog seems better. Damage inside can show later.',
    ],
    donts: [
      'Do not use ice or ice-cold water: it slows the cooling.',
      'Do not leave a wet towel lying on the dog: it traps heat.',
      'Do not force water into the mouth.',
    ],
    canWait: 'Cool your dog first, then go. Do not wait at home.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'bleeding',
    title: 'Bleeding and wounds',
    signs: ['blood', 'cut', 'wound', 'bite wound', 'fight', 'glass'],
    summary: 'Cuts from glass or fights, bite wounds and torn nails.',
    urgent: true,
    redFlags: [
      'Blood spurting or pulsing',
      'Still bleeding after 10 minutes of pressure',
      'A deep wound on the chest or belly',
      'Pale gums or weakness',
    ],
    steps: [
      'Press a clean cloth firmly on the wound for 5 minutes without lifting it to look.',
      'If blood soaks through, add more cloth on top. Do not remove the first one.',
      'Wrap a bandage over it, firm but not tight. You should fit a finger under it.',
      'See a vet today. Bite wounds get infected easily, even small ones.',
    ],
    donts: [
      'Do not put turmeric, powders or pastes into a deep wound.',
      'Do not pull out anything stuck in the wound.',
      'Do not tie a tight band above the wound unless a vet tells you to.',
    ],
    canWait:
      'A small graze that has stopped bleeding can wait for a vet visit in the next day. Keep it clean.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'choking',
    title: 'Choking',
    signs: ['choking', 'bone stuck', 'cannot breathe', 'pawing mouth', 'gagging'],
    summary: 'Something is stuck in the mouth or throat: a bone, a ball, a toy.',
    urgent: true,
    redFlags: ['Blue or grey tongue and gums', 'Cannot breathe or make sound', 'Collapse'],
    steps: [
      'Open the mouth and look. If you can see the object and grip it, pull it out gently.',
      'If you cannot remove it and the dog cannot breathe: stand behind the dog and give five firm pushes just under the ribs, upward and forward.',
      'Look in the mouth again. Repeat if needed, and go to a vet straight away.',
    ],
    donts: [
      'Do not push your fingers blindly down the throat: you can push it deeper.',
      'Do not pour water into the mouth.',
    ],
    canWait:
      'If your dog is coughing but breathing well, go to a vet now anyway. Do not wait for it to pass.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'seizures',
    title: 'Fits and seizures',
    signs: ['fits', 'seizure', 'shaking', 'jerking', 'foaming', 'mirgi'],
    summary: 'Sudden shaking, paddling legs, foaming or falling over.',
    urgent: false,
    redFlags: [
      'A fit longer than 5 minutes',
      'Two or more fits in a day',
      'Not waking up between fits',
    ],
    steps: [
      'Move things away the dog could hit. Dim the lights and keep it quiet.',
      'Time the fit. A phone video helps the vet.',
      'Afterwards your dog may be confused or blind for a while. Stay close and keep them calm.',
      'Call a vet the same day, or go now if any red flag is true.',
    ],
    donts: ['Do not put your hand or anything in the mouth. Dogs do not swallow their tongue.'],
    canWait: 'A single short fit with a quick recovery: see a vet within a day.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'vomiting-diarrhoea',
    title: 'Vomiting and diarrhoea',
    signs: ['vomit', 'loose motion', 'diarrhoea', 'not eating', 'upset stomach'],
    summary: 'Common, and often mild. Puppies and old dogs get weak fast.',
    urgent: false,
    redFlags: [
      'Blood in vomit or stool',
      'A puppy not yet fully vaccinated (parvo risk)',
      'Vomiting again and again',
      'Very weak or tummy swollen',
    ],
    steps: [
      'Offer small amounts of water often.',
      'Rest the stomach for a few hours, then give small meals of plain boiled rice with boiled chicken.',
      'See a vet if it lasts more than a day or any red flag is true.',
    ],
    donts: ['Do not give human medicines for loose motions or pain. Some are poisonous to dogs.'],
    canWait: 'One or two episodes in an adult dog who is bright and drinking: watch for a day.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'tick-fever',
    title: 'Tick fever signs',
    signs: ['tick', 'fever', 'not eating', 'pale gums', 'red urine', 'weak'],
    summary: 'Infections spread by ticks are common in India and can be deadly if missed.',
    urgent: false,
    redFlags: [
      'Pale gums',
      'Red or brown urine',
      'Bleeding from the nose',
      'Not eating for a day or more',
    ],
    steps: [
      'Check your dog for ticks: ears, between toes, neck and armpits.',
      'See a vet and ask for a blood test. Tick fever needs medicine from a vet.',
    ],
    donts: ['Do not pull ticks off by the body or burn them. Use a tick remover and twist gently.'],
    canWait: 'A tick on a dog who is eating and active: remove it and watch for two weeks.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'eye-injury',
    title: 'Eye injury',
    signs: ['eye', 'scratch', 'squinting', 'red eye', 'eye closed', 'eye discharge'],
    summary: 'A scratched, swollen or bulging eye. Common in flat-faced breeds.',
    urgent: false,
    redFlags: ['The eye bulges out', 'Something stuck in the eye', 'Eye is cloudy or bleeding'],
    steps: [
      'Stop your dog from rubbing or scratching it. A cone helps.',
      'If the eye bulges out, keep it wet with a clean cloth soaked in clean water and go now.',
      'See a vet the same day.',
    ],
    donts: ['Do not use human eye drops.'],
    canWait: 'It should not wait past today. Eyes get worse quickly.',
    reviewer: null,
    reviewedAt: null,
  },
  {
    slug: 'birthing',
    title: 'Problems giving birth',
    signs: ['puppies', 'pregnant', 'labour', 'delivery', 'whelping'],
    summary: 'Most mothers manage alone. Know when to get help.',
    urgent: false,
    redFlags: [
      'Strong straining for 30 minutes with no puppy',
      'More than 2 hours between puppies with more to come',
      'Green or black discharge before the first puppy',
      'The mother is very weak or shaking',
    ],
    steps: [
      'Give her a quiet, warm corner with clean sheets.',
      'Note the time each puppy arrives.',
      'Call a vet if any red flag is true.',
    ],
    donts: ['Do not pull a puppy that is stuck.'],
    canWait: 'Calm labour with puppies coming steadily: watch quietly.',
    reviewer: null,
    reviewedAt: null,
  },
]

export async function loadGuides(): Promise<Guide[]> {
  return GUIDES
}

export async function loadGuide(slug: string): Promise<Guide | undefined> {
  return GUIDES.find((guide) => guide.slug === slug)
}

/** Guides whose title, summary or signs contain every word typed. */
export function findGuides(guides: Guide[], words: string): Guide[] {
  const terms = words.toLowerCase().split(/\s+/).filter(Boolean)
  if (terms.length === 0) return guides
  return guides.filter((guide) => {
    const text = [guide.title, guide.summary, ...guide.signs].join(' ').toLowerCase()
    return terms.every((term) => text.includes(term))
  })
}
