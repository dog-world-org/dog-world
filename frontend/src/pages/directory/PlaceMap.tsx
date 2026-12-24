import 'leaflet/dist/leaflet.css'
import L from 'leaflet'
import { MapContainer, Marker, Popup, TileLayer } from 'react-leaflet'
import { Link } from 'react-router'
import { usePublicSettings } from '../../data/settings'

/** A map of places. Loaded only when someone opens the map, so the list stays fast on slow phones. */
export type Pin = {
  slug: string
  name: string
  latitude: number | null
  longitude: number | null
  href: string
  label?: string | null
}

// Leaflet's default marker images do not survive bundling, so draw a dot in our colour. The look is
// the `dw-pin` class in index.css: the security policy blocks inline styles.
const dot = L.divIcon({
  className: 'dw-pin',
  iconSize: [22, 22],
  iconAnchor: [11, 11],
})

export default function PlaceMap({ pins }: { pins: Pin[] }) {
  const settings = usePublicSettings()
  if (settings.isPending) return null
  const tileUrl = settings.data?.mapTileUrl ?? 'https://tile.openstreetmap.org/{z}/{x}/{y}.png'
  const attribution =
    settings.data?.mapAttribution ??
    '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
  return (
    <MapContainer
      center={[12.97, 77.6]}
      zoom={11}
      scrollWheelZoom={false}
      className="h-[60vh] min-h-80 w-full rounded-2xl ring-1 ring-hairline"
    >
      <TileLayer attribution={attribution} url={tileUrl} />
      {pins.map(
        (pin) =>
          pin.latitude !== null &&
          pin.longitude !== null && (
            <Marker key={pin.slug} position={[pin.latitude, pin.longitude]} icon={dot}>
              <Popup>
                <Link to={pin.href} className="font-semibold">
                  {pin.name}
                </Link>
                {pin.label && <div>{pin.label}</div>}
              </Popup>
            </Marker>
          ),
      )}
    </MapContainer>
  )
}
