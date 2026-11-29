import { useEffect, useState } from 'react';
import { getPhotoPublication, setPhotoPublication } from '../../services/photoService';
import '../../styles/components/photos/PhotoPublicationControl.css';

export default function PhotoPublicationControl({ photoId }) {
    const [published, setPublished] = useState(null);
    const [error, setError] = useState('');
    const [saving, setSaving] = useState(false);
    const [attempt, setAttempt] = useState(0);

    useEffect(() => {
        let active = true;
        getPhotoPublication(photoId)
            .then(result => { if (active) setPublished(result.published); })
            .catch(err => { if (active) setError(err.message); });
        return () => { active = false; };
    }, [photoId, attempt]);

    async function changePublication() {
        setSaving(true);
        setError('');
        try {
            const result = await setPhotoPublication(photoId, !published);
            setPublished(result.published);
        } catch (err) {
            setError(err.message);
        } finally {
            setSaving(false);
        }
    }

    return (
        <div>
            {error && <p role="alert">{error}</p>}
            {published !== null ? (
                <button type="button" className="photo-details-edit photo-publication-button"
                    data-published={published} onClick={changePublication} disabled={saving}>
                    {published ? 'Umakni objavo' : 'Objavi'}
                </button>
            ) : error ? (
                <button type="button" className="photo-details-edit" onClick={() => {
                    setError('');
                    setAttempt(count => count + 1);
                }}>Znova preveri stanje objave</button>
            ) : <p role="status">Preverjanje stanja objave …</p>}
        </div>
    );
}
