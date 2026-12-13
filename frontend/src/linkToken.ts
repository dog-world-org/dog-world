/** Email links look like /reset#token=abc. */
export function linkToken(hash: string): string {
  return new URLSearchParams(hash.slice(1)).get('token') ?? ''
}
