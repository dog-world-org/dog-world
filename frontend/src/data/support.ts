/**
 * Organisations people can give to directly. UI-first sample: these groups are real Bengaluru
 * organisations from the V1 data, but none has signed up as a partner yet and nothing is checked.
 * Dog World never handles the money: every button goes to the organisation's own page.
 */
export type Ngo = {
  slug: string
  name: string
  area: string
  does: string[]
  about: string
  website: string | null
  donateUrl: string | null
  upi: string | null
  fcra: boolean
}

export const NGOS: Ngo[] = [
  {
    slug: 'cupa',
    name: 'CUPA (Compassion Unlimited Plus Action)',
    area: 'Hebbal and R.T. Nagar',
    does: ['Hospital', 'Rescue', 'Adoption', 'Sterilisation'],
    about:
      'Runs a trauma and rescue centre, a small animal hospital, adoptions and a sterilisation centre.',
    website: 'https://cupabangalore.org',
    donateUrl: 'https://cupabangalore.org',
    upi: null,
    fcra: false,
  },
  {
    slug: 'vosd',
    name: 'VOSD (Voice of Stray Dogs)',
    area: 'Bengaluru',
    does: ['Sanctuary', 'Rescue'],
    about: 'Rescues and cares for street dogs, including dogs who cannot go back to the street.',
    website: 'https://www.vosd.in',
    donateUrl: 'https://www.vosd.in',
    upi: null,
    fcra: false,
  },
  {
    slug: 'karuna',
    name: 'Karuna Animal Welfare Association',
    area: 'Hebbal',
    does: ['Rescue', 'Shelter'],
    about: 'Rescue and shelter on the Veterinary College campus in Hebbal.',
    website: null,
    donateUrl: null,
    upi: null,
    fcra: false,
  },
  {
    slug: 'care',
    name: 'Charlie’s Animal Rescue Centre (CARE)',
    area: 'Yelahanka',
    does: ['Rescue', 'Shelter', 'Adoption'],
    about: 'Rescue centre and shelter in north Bengaluru.',
    website: null,
    donateUrl: null,
    upi: null,
    fcra: false,
  },
  {
    slug: 'praana',
    name: 'Praana Animal Foundation',
    area: 'Whitefield',
    does: ['Ambulance', 'Rescue'],
    about: 'Animal ambulance and rescue in east Bengaluru.',
    website: null,
    donateUrl: null,
    upi: null,
    fcra: false,
  },
]

export async function loadNgos(): Promise<Ngo[]> {
  return NGOS
}
