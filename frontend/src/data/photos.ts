/** Photos are made this small (longest side, in pixels) before they leave the phone. */
export const LONGEST_SIDE = 1600

/**
 * Makes a photo smaller before upload, so it is quick on a slow connection. Drawing it again also turns
 * it the right way up (browsers follow the phone's rotation note) and leaves the hidden data behind.
 * If the browser cannot do this, the original goes; the server shrinks and cleans it anyway.
 */
export async function shrinkPhoto(file: File): Promise<Blob> {
  if (typeof createImageBitmap !== 'function') return file
  try {
    const picture = await createImageBitmap(file)
    const scale = Math.min(1, LONGEST_SIDE / Math.max(picture.width, picture.height))
    const canvas = document.createElement('canvas')
    canvas.width = Math.round(picture.width * scale)
    canvas.height = Math.round(picture.height * scale)
    const context = canvas.getContext('2d')
    if (!context) return file
    context.drawImage(picture, 0, 0, canvas.width, canvas.height)
    picture.close()
    const small = await new Promise<Blob | null>((done) => canvas.toBlob(done, 'image/jpeg', 0.85))
    return small ?? file
  } catch {
    return file
  }
}
