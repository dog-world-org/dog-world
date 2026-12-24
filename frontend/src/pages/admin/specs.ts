import type { Field, Form } from './fields'

/** Which form each admin section uses, and what a new entry starts with. */
export type EditKind = 'places' | 'articles' | 'foods' | 'breeds' | 'shop-links'

const SLUG = '[a-z0-9]+(-[a-z0-9]+)*'
const WEB = 'https?://\\S+'
const PHONE = '[0-9 +()\\-]{3,20}'

const isType =
  (...types: string[]) =>
  (form: Form) =>
    types.includes(String(form.type))
const isKind =
  (...kinds: string[]) =>
  (form: Form) =>
    kinds.includes(String(form.kind))
const notKind =
  (...kinds: string[]) =>
  (form: Form) =>
    !kinds.includes(String(form.kind))

export const PLACE_TYPES = [
  'HOSPITAL',
  'CLINIC',
  'RESCUE',
  'AMBULANCE',
  'SHELTER',
  'HELPLINE',
  'NGO',
  'FEEDING_SPOT',
  'LEGAL_AID',
  'LAWYER',
  'GROOMER',
  'HOME_VET',
]

const SOURCES: Field = {
  path: 'sources',
  label: 'Sources',
  type: 'sources',
  hint: 'One per line: title | https://link | date checked',
}

export const SHOP_CATEGORIES = ['FOOD', 'HEALTH', 'WALK', 'HOME', 'PLAY']

export const FIELDS: Record<EditKind, Field[]> = {
  'shop-links': [
    { path: 'title', label: 'Title', type: 'text', required: true },
    {
      path: 'category',
      label: 'Category',
      type: 'select',
      options: SHOP_CATEGORIES,
      required: true,
    },
    {
      path: 'partner',
      label: 'Shop',
      type: 'text',
      required: true,
      hint: 'For example Supertails',
    },
    {
      path: 'url',
      label: 'Link',
      type: 'text',
      required: true,
      pattern: 'https://\\S+',
      hint: 'The full https:// address, with the affiliate code if there is one',
    },
    { path: 'priceText', label: 'Price', type: 'text', hint: 'As shown, for example ₹450' },
    { path: 'why', label: 'Why we suggest it', type: 'textarea' },
    {
      path: 'tone',
      label: 'Card colour',
      type: 'text',
      pattern: '#[0-9a-fA-F]{6}',
      hint: '#rrggbb',
    },
    { path: 'position', label: 'Order in its category', type: 'number' },
    { path: 'lastCheckedAt', label: 'Link last checked', type: 'date' },
  ],
  places: [
    { path: 'type', label: 'Type', type: 'select', options: PLACE_TYPES, required: true },
    { path: 'name', label: 'Name', type: 'text', required: true },
    {
      path: 'slug',
      label: 'Web address name',
      type: 'text',
      pattern: SLUG,
      hint: 'Lower case and dashes, such as cessna-domlur. Left empty, it is made from the name.',
    },
    { path: 'city', label: 'City', type: 'text' },
    { path: 'area', label: 'Area', type: 'text' },
    { path: 'ward', label: 'Ward', type: 'text' },
    { path: 'address', label: 'Address', type: 'textarea' },
    {
      path: 'latitude',
      label: 'Latitude',
      type: 'number',
      hint: 'From Google Maps: press and hold the building, then copy the first number.',
    },
    { path: 'longitude', label: 'Longitude', type: 'number', hint: 'The second number.' },
    {
      path: 'details.location_approx',
      label: 'The position is only the rough area',
      type: 'checkbox',
    },
    {
      path: 'phones',
      label: 'Phone numbers',
      type: 'lines',
      hint: 'One per line, the one to call first on top.',
    },
    { path: 'whatsapp', label: 'WhatsApp number', type: 'text', pattern: PHONE },
    { path: 'website', label: 'Website', type: 'text', pattern: WEB },
    { path: 'details.email', label: 'Email', type: 'text' },
    { path: 'is24x7', label: 'Open 24 hours, every day', type: 'checkbox' },
    {
      path: 'hours',
      label: 'Opening hours',
      type: 'hours',
      hint: 'One line per day: mon 09:00-13:00, 16:00-20:00. Days not listed are closed.',
      when: (form) => !form.is24x7,
    },
    { path: 'details.note', label: 'Note for visitors', type: 'textarea' },
    {
      path: 'details.approving_body',
      label: 'Approved by (for example GBA)',
      type: 'text',
      required: true,
      when: isType('FEEDING_SPOT'),
    },
    { path: 'details.landmark', label: 'Landmark', type: 'text', when: isType('FEEDING_SPOT') },
    { path: 'details.times', label: 'Feeding times', type: 'text', when: isType('FEEDING_SPOT') },
    {
      path: 'details.donation_url',
      label: 'Donation page',
      type: 'text',
      pattern: WEB,
      when: isType('NGO', 'RESCUE', 'SHELTER'),
    },
    {
      path: 'details.upi_id',
      label: 'UPI ID',
      type: 'text',
      when: isType('NGO', 'RESCUE', 'SHELTER'),
    },
    {
      path: 'details.source_url',
      label: 'Where this came from (link)',
      type: 'text',
      pattern: WEB,
      hint: 'Needed before an unchecked place is shown.',
    },
    { path: 'details.source_date', label: 'Date you read the source', type: 'date' },
  ],
  articles: [
    {
      path: 'kind',
      label: 'Kind',
      type: 'select',
      options: ['FIRST_AID', 'LAW_GUIDE', 'FAQ', 'LEGAL_FAQ', 'GENERAL', 'PAGE'],
      required: true,
    },
    { path: 'title', label: 'Title', type: 'text', required: true },
    {
      path: 'slug',
      label: 'Web address name',
      type: 'text',
      pattern: SLUG,
      hint: 'Left empty, it is made from the title.',
    },
    { path: 'summary', label: 'Summary (one or two lines)', type: 'textarea' },
    {
      path: 'topic',
      label: 'Topic',
      type: 'select',
      options: ['', 'RESCUE', 'STERILISATION', 'FEEDING', 'NEIGHBOURS'],
      when: isKind('FAQ'),
    },
    {
      path: 'needsVet',
      label: 'Needs a vet to review it',
      type: 'checkbox',
      when: notKind('FIRST_AID'),
    },
    {
      path: 'urgent',
      label: 'Urgent (shown first and on Emergency)',
      type: 'checkbox',
      when: isKind('FIRST_AID'),
    },
    {
      path: 'signs',
      label: 'Words people search for',
      type: 'lines',
      hint: 'One per line, Indian words too.',
      when: isKind('FIRST_AID'),
    },
    {
      path: 'redFlags',
      label: 'Go to a vet now if you see',
      type: 'lines',
      when: isKind('FIRST_AID'),
    },
    { path: 'steps', label: 'What to do, in order', type: 'lines', when: isKind('FIRST_AID') },
    { path: 'donts', label: 'Do not', type: 'lines', when: isKind('FIRST_AID') },
    {
      path: 'canWait',
      label: 'When it can wait for a vet visit',
      type: 'textarea',
      when: isKind('FIRST_AID'),
    },
    {
      path: 'body',
      label: 'Text',
      type: 'textarea',
      hint: 'Plain text. Start a line with "- " for a list.',
      when: notKind('FIRST_AID'),
    },
    { path: 'position', label: 'Order in its list', type: 'number', required: true },
    { path: 'lastReviewed', label: 'Content last checked on', type: 'date', required: true },
    SOURCES,
  ],
  foods: [
    { path: 'name', label: 'Name', type: 'text', required: true },
    {
      path: 'slug',
      label: 'Web address name',
      type: 'text',
      pattern: SLUG,
      hint: 'Left empty, it is made from the name.',
    },
    {
      path: 'aliases',
      label: 'Other names',
      type: 'lines',
      hint: 'One per line, Indian names too (angoor, kishmish).',
    },
    {
      path: 'verdict',
      label: 'Verdict',
      type: 'select',
      options: ['SAFE', 'CAUTION', 'TOXIC'],
      required: true,
    },
    { path: 'why', label: 'Why', type: 'textarea', required: true },
    { path: 'symptoms', label: 'Signs to watch for', type: 'textarea' },
    { path: 'whatToDo', label: 'What to do', type: 'textarea' },
    {
      path: 'guideSlug',
      label: 'First aid guide to link (web address name)',
      type: 'text',
      pattern: SLUG,
    },
    SOURCES,
  ],
  breeds: [
    { path: 'name', label: 'Name', type: 'text', required: true },
    {
      path: 'slug',
      label: 'Web address name',
      type: 'text',
      pattern: SLUG,
      hint: 'Left empty, it is made from the name.',
    },
    { path: 'aliases', label: 'Other names', type: 'lines' },
    { path: 'indian', label: 'Indian breed', type: 'checkbox' },
    {
      path: 'size',
      label: 'Size',
      type: 'select',
      options: ['SMALL', 'MEDIUM', 'LARGE'],
      required: true,
    },
    {
      path: 'energy',
      label: 'Energy',
      type: 'select',
      options: ['LOW', 'MEDIUM', 'HIGH'],
      required: true,
    },
    {
      path: 'coat',
      label: 'Coat',
      type: 'select',
      options: ['SHORT', 'MEDIUM', 'LONG'],
      required: true,
    },
    {
      path: 'heatTolerance',
      label: 'Copes with heat',
      type: 'select',
      options: ['LOW', 'MEDIUM', 'HIGH'],
      required: true,
    },
    { path: 'apartmentFit', label: 'Fine in a flat', type: 'checkbox' },
    { path: 'weightKgMin', label: 'Weight from (kg)', type: 'number', required: true },
    { path: 'weightKgMax', label: 'Weight to (kg)', type: 'number', required: true },
    { path: 'lifespanMin', label: 'Lifespan from (years)', type: 'number', required: true },
    { path: 'lifespanMax', label: 'Lifespan to (years)', type: 'number', required: true },
    { path: 'origin', label: 'Origin', type: 'text' },
    { path: 'tagline', label: 'One line about the breed', type: 'text' },
    { path: 'tabs.overview', label: 'Overview', type: 'textarea' },
    {
      path: 'healthItems',
      label: 'Health',
      type: 'health',
      hint: 'One per line: DISEASE, ALLERGY or FOOD | name | note',
    },
    { path: 'tabs.food', label: 'Food', type: 'textarea' },
    { path: 'tabs.care', label: 'Care', type: 'textarea' },
    { path: 'tabs.india', label: 'In India', type: 'textarea' },
    {
      path: 'tone',
      label: 'Picture colour',
      type: 'text',
      pattern: '#[0-9a-fA-F]{6}',
      hint: 'Such as #d6a574',
    },
    { path: 'position', label: 'Order in the list', type: 'number', required: true },
    SOURCES,
  ],
}

const today = () => new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Kolkata' })

/** What a new entry starts with. Lists start empty; a vet's review is never part of a new entry. */
export function blank(kind: EditKind): Form {
  switch (kind) {
    case 'shop-links':
      return { category: 'FOOD', tone: '#e5e7eb', position: 0, lastCheckedAt: today() }
    case 'places':
      return {
        type: 'HOSPITAL',
        city: 'Bengaluru',
        phones: [],
        hours: {},
        is24x7: false,
        details: {},
      }
    case 'articles':
      return {
        kind: 'FIRST_AID',
        position: 0,
        signs: [],
        urgent: false,
        needsVet: false,
        redFlags: [],
        steps: [],
        donts: [],
        reviewer: {},
        lastReviewed: today(),
        sources: [],
      }
    case 'foods':
      return { aliases: [], verdict: 'CAUTION', reviewer: {}, sources: [] }
    case 'breeds':
      return {
        aliases: [],
        indian: false,
        size: 'MEDIUM',
        energy: 'MEDIUM',
        coat: 'SHORT',
        heatTolerance: 'MEDIUM',
        apartmentFit: false,
        tabs: {},
        healthItems: [],
        tone: '#d6a574',
        position: 0,
        reviewer: {},
        sources: [],
      }
  }
}

/** "Cessna Lifeline, Domlur" becomes "cessna-lifeline-domlur". */
export function slugFrom(text: string): string {
  return text
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 80)
}
