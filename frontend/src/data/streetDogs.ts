/**
 * The street dog law and feeder guide. UI-first sample, summarised from Plan.md section 8 and the
 * legal FAQ sources; a lawyer has not reviewed it. Becomes LAW_GUIDE articles (PENDING 13, 24).
 */
export type GuidePart = {
  id: string
  title: string
  points: string[]
  sources: { title: string; url: string }[]
}

export const LAW_GUIDE: GuidePart[] = [
  {
    id: 'feeders',
    title: 'If you feed street dogs',
    points: [
      'Since the Supreme Court order of 22 August 2025, feed only at feeding places the city has set up, not on roads or footpaths.',
      'In February 2026 the GBA was reported to have named about 450 feeding centres in Bengaluru. Ask 1533 or your ward office for the nearest.',
      'Keep the spot clean, feed at quiet times and take away leftover food and plates.',
      'Help get the dogs you feed sterilised and vaccinated against rabies. It protects them and calms neighbours.',
    ],
    sources: [
      {
        title: 'Supreme Court order, 22 Aug 2025',
        url: 'https://api.sci.gov.in/supremecourt/2025/41706/41706_2025_3_1501_63567_Order_22-Aug-2025.pdf',
      },
    ],
  },
  {
    id: 'rwa',
    title: 'What housing societies (RWAs) must do',
    points: [
      'Under the ABC Rules 2023, a society must arrange a feeding place for the community dogs in its area. It may not simply ban feeding.',
      'Societies cannot remove or relocate sterilised dogs. Dogs are returned to the place they were picked up from.',
      'Disagreements should go to the society’s animal welfare committee or the local body, not to threats.',
    ],
    sources: [],
  },
  {
    id: 'abc',
    title: 'Sterilisation (ABC)',
    points: [
      'Only organisations recognised by the Animal Welfare Board of India (AWBI) may catch and sterilise street dogs.',
      'After the operation and rabies vaccine, the dog goes back to the same area.',
      'To get a dog sterilised in Bengaluru, call the 1533 helpline.',
    ],
    sources: [],
  },
  {
    id: 'court',
    title: 'Recent Supreme Court orders, simply put',
    points: [
      '22 Aug 2025: feeding only at designated spots; feeding on streets can be acted against.',
      '7 Nov 2025: dogs to be removed from institutional premises such as schools, hospitals and bus stands.',
      '19 May 2026: confirmed the earlier orders, allowed putting down dogs that are rabid or proven dangerous after a vet’s assessment, and made caregivers more responsible. High Courts watch how the orders are followed.',
    ],
    sources: [],
  },
  {
    id: 'cruelty',
    title: 'If you see cruelty',
    points: [
      'If it is happening now, call 112.',
      'Killing, poisoning or maiming an animal is an offence under section 325 of the Bharatiya Nyaya Sanhita (BNS), with up to five years in prison. Police can act without a court order.',
      'Note the time and place, take photos or video from a safe distance, and get the names of witnesses.',
      'Go to the police station and ask for an FIR. If they refuse, ask for a written acknowledgement and contact a legal aid group.',
      'Never post the face or address of the person on social media. Let the police act.',
    ],
    sources: [],
  },
]

export async function loadLawGuide(): Promise<GuidePart[]> {
  return LAW_GUIDE
}
