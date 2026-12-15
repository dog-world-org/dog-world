import 'leaflet/dist/leaflet.css'
import L from 'leaflet'
import { MapContainer, Marker, Popup, TileLayer } from 'react-leaflet'
import { Link } from 'react-router'

/** A map of places. Loaded only when someone opens the map, so the list stays fast on slow phones. */
export type Pin = {
  slug: string
  name: string
  latitude: number
  longitude: number
  href: string
  label?: string
}

// Leaflet's default marker images do not survive bundling, so draw a simple dot in our colour.
const dot = L.divIcon({
  className: '',
  html: '<span style="display:block;width:22px;height:22px;border-radius:50%;background:var(--primary);border:3px solid var(--surface);box-shadow:0 0 0 1px var(--line)"></span>',
  iconSize: [22, 22],
  iconAnchor: [11, 11],
})

export default function PlaceMap({ pins }: { pins: Pin[] }) {
  return (
    <MapContainer
      center={[12.97, 77.6]}
      zoom={11}
      scrollWheelZoom={false}
      className="h-[60vh] min-h-80 w-full rounded-2xl ring-1 ring-hairline"
    >
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      {pins.map((pin) => (
        <Marker key={pin.slug} position={[pin.latitude, pin.longitude]} icon={dot}>
          <Popup>
            <Link to={pin.href} className="font-semibold">
              {pin.name}
            </Link>
            {pin.label && <div>{pin.label}</div>}
          </Popup>
        </Marker>
      ))}
    </MapContainer>
  )
}
