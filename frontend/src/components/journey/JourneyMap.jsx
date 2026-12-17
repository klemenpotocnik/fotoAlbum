import { useEffect, useRef, useState } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerIconRetina from 'leaflet/dist/images/marker-icon-2x.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';
import { getPhotoUrl } from '../../services/photoService';
import { journeyName } from '../../utils/journey';

const icon = L.icon({
    iconUrl: markerIcon, iconRetinaUrl: markerIconRetina, shadowUrl: markerShadow,
    iconSize: [25, 41], iconAnchor: [12, 41], popupAnchor: [1, -34], shadowSize: [41, 41],
});

export default function JourneyMap({ photos, route, selectedId, onSelect }) {
    const container = useRef(null);
    const mapRef = useRef(null);
    const markers = useRef(new Map());
    const [tileError, setTileError] = useState(false);

    useEffect(() => {
        const map = L.map(container.current).setView([46.15, 14.99], 7);
        mapRef.current = map;
        const tiles = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
            maxZoom: 19,
        }).addTo(map);
        const reportError = () => setTileError(true);
        tiles.on('tileerror', reportError);
        const observer = new ResizeObserver(() => map.invalidateSize());
        observer.observe(container.current);
        return () => {
            observer.disconnect();
            tiles.off('tileerror', reportError);
            map.remove();
            mapRef.current = null;
        };
    }, []);

    useEffect(() => {
        const map = mapRef.current;
        const layer = L.layerGroup().addTo(map);
        const nextMarkers = new Map();
        photos.forEach(photo => {
            // DOM besedilo prepreči, da bi se naslov fotografije izvajal kot HTML.
            const popup = document.createElement('div');
            const image = document.createElement('img');
            image.src = getPhotoUrl(photo.id);
            image.alt = journeyName(photo);
            image.className = 'journey-popup-image';
            const title = document.createElement('p');
            title.textContent = journeyName(photo);
            popup.append(image, title);
            const marker = L.marker([photo.latitude, photo.longitude], {
                icon, title: journeyName(photo), alt: journeyName(photo),
            }).bindPopup(popup).addTo(layer);
            marker.on('click', () => onSelect(photo.id));
            nextMarkers.set(photo.id, marker);
        });
        markers.current = nextMarkers;
        if (route.length >= 2) {
            L.polyline(route.map(photo => [photo.latitude, photo.longitude]), {
                color: '#155eab', weight: 3,
            }).addTo(layer);
        }
        if (photos.length) {
            map.fitBounds(L.latLngBounds(photos.map(photo => [photo.latitude, photo.longitude])), {
                padding: [35, 35], maxZoom: 14,
            });
        }
        return () => {
            map.removeLayer(layer);
            markers.current = new Map();
        };
    }, [photos, route, onSelect]);

    useEffect(() => {
        const marker = markers.current.get(selectedId);
        if (marker) {
            mapRef.current.setView(marker.getLatLng(), Math.max(mapRef.current.getZoom(), 12));
            marker.openPopup();
        } else {
            mapRef.current.closePopup();
        }
    }, [selectedId, photos]);

    return <div>
        <div ref={container} className="journey-map" role="region" aria-label="Zemljevid lokacij fotografij" />
        {tileError && <p role="status">Podlage zemljevida ni mogoče naložiti. Preveri povezavo in poskusi ponovno odpreti zavihek Potovanje. Časovnica je še vedno na voljo.</p>}
    </div>;
}
