import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { getAlbumJourney } from '../../services/journeyService';
import { getPhotoUrl } from '../../services/photoService';
import { hasLocation, journeyName, routePhotos, timelinePhotos } from '../../utils/journey';
import JourneyMap from './JourneyMap';
import '../../oblika/AlbumJourney.css';

export default function AlbumJourney({ albumId }) {
    const [photos, setPhotos] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [attempt, setAttempt] = useState(0);
    const [selectedId, setSelectedId] = useState(null);
    const entries = useRef(new Map());

    useEffect(() => {
        let active = true;
        async function load() {
            setLoading(true);
            setError('');
            try {
                const data = await getAlbumJourney(albumId);
                if (active) {
                    setPhotos(data);
                    setSelectedId(null);
                }
            } catch (failure) {
                if (active) setError(failure.message || 'Potovanja ni mogoče naložiti.');
            } finally {
                if (active) setLoading(false);
            }
        }
        load();
        return () => { active = false; };
    }, [albumId, attempt]);

    const located = useMemo(() => photos.filter(hasLocation), [photos]);
    const timeline = useMemo(() => timelinePhotos(photos), [photos]);
    const route = useMemo(() => routePhotos(photos), [photos]);
    const selectPhoto = useCallback(id => {
        setSelectedId(id);
        entries.current.get(id)?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }, []);

    if (loading) return <p role="status">Nalaganje potovanja...</p>;
    if (error) return <section className="album-journey">
        <p role="alert">Potovanja ni mogoče naložiti: {error}</p>
        <button onClick={() => setAttempt(value => value + 1)}>Poskusi znova</button>
    </section>;

    return <section className="album-journey" aria-label="Potovanje">
        <h2>Potovanje</h2>
        {photos.length === 0 && <p>Album še nima fotografij.</p>}
        <div className="journey-layout">
            <section aria-label="Lokacije fotografij">
                <h3>Zemljevid</h3>
                {located.length ? <JourneyMap photos={located} route={route}
                    selectedId={selectedId} onSelect={selectPhoto} />
                    : <p>V tem albumu ni fotografij z lokacijo</p>}
                {located.length > 0 && <p>Oznake prikazujejo lokacije fotografij. Črta poveže fotografije z znanim datumom posnetka po časovnem vrstnem redu.</p>}
            </section>
            <section aria-label="Časovnica fotografij">
                <h3>Časovnica</h3>
                {!timeline.length && <p>V tem albumu ni fotografij z datumom posnetka</p>}
                <ol className="journey-timeline">
                    {timeline.map(photo => <li key={photo.id}
                        ref={node => { if (node) entries.current.set(photo.id, node); else entries.current.delete(photo.id); }}>
                        <button className={`journey-entry${selectedId === photo.id ? ' journey-entry-selected' : ''}`}
                            aria-pressed={selectedId === photo.id} onClick={() => selectPhoto(photo.id)}>
                            <img src={getPhotoUrl(photo.id)} alt={journeyName(photo)} loading="lazy" />
                            <span><strong>{journeyName(photo)}</strong>
                                <time dateTime={photo.dateTaken}>{new Date(photo.dateTaken).toLocaleString('sl-SI')}</time>
                                {!hasLocation(photo) && <span>Brez lokacije</span>}
                            </span>
                        </button>
                    </li>)}
                </ol>
            </section>
        </div>
    </section>;
}
