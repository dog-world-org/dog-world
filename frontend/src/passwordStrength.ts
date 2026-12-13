/** A hint only. The server decides which passwords are allowed. */
export function passwordStrength(password: string): 'tooShort' | 'fair' | 'strong' {
  if (password.length < 10) return 'tooShort'
  const kinds = [/[a-z]/, /[A-Z]/, /[0-9]/, /[^a-zA-Z0-9]/].filter((kind) => kind.test(password))
  return password.length >= 14 || kinds.length >= 3 ? 'strong' : 'fair'
}
