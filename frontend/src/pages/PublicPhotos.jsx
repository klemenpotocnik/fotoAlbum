import { useEffect, useRef, useState } from 'react';
import PublicPhotoCard from '../components/photos/PublicPhotoCard';
import PublicPhotoDescription from '../components/photos/PublicPhotoDescription';
import { getPublicPhotos } from '../services/photoService';
import '../styles/pages/PublicPhotos.css';

export default function PublicPhotos() {
    const [photos, setPhotos] = useState(null);
    const [error, setError] = useState('');
    const [attempt, setAttempt] = useState(0);
    const [selectedPhoto, setSelectedPhoto] = useState(null);
    const trigger = useRef(null);

    useEffect(() => {
        let active = true;
        getPublicPhotos()
            .then(result => { if (active) setPhotos(result); })
            .catch(err => { if (active) setError(err.message); });
        return () => { active = false; };
    }, [attempt]);

    function openDescription(photo, button) {
        trigger.current = button;
        setSelectedPhoto(photo);
    }

    function closeDescription() {
        setSelectedPhoto(null);
        trigger.current?.focus();
        trigger.current = null;
    }

    return (
        <main className="public-photos">
            <h1>Javne fotografije</h1>
            {error && (
                <div>
                    <p role="alert">{error}</p>
                    <button type="button" className="public-photos-retry" onClick={() => {
                        setError('');
                        setAttempt(count => count + 1);
                    }}>Poskusi znova</button>
                </div>
            )}
            {!photos && !error && <p role="status">Nalaganje fotografij …</p>}
            {photos?.length === 0 && <p>Trenutno ni javnih fotografij.</p>}
            {photos?.length > 0 && (
                <div className="public-photos-grid">
                    {photos.map(photo => <PublicPhotoCard key={photo.id} photo={photo} onOpen={openDescription} />)}
                </div>
            )}
            {selectedPhoto && <PublicPhotoDescription description={selectedPhoto.description} onClose={closeDescription} />}
        </main>
    );
}
