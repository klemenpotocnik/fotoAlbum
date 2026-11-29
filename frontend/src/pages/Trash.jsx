import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { getAlbums } from '../services/albumService';
import { getTrashPhotos, getTrashPhotoUrl, restorePhoto } from '../services/photoService';
import '../oblika/Trash.css';

export default function Trash() {
    const [photos, setPhotos] = useState([]);
    const [albums, setAlbums] = useState([]);
    const [selectedAlbums, setSelectedAlbums] = useState({});
    const [loading, setLoading] = useState(true);
    const [busy, setBusy] = useState(null);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [reload, setReload] = useState(0);

    useEffect(() => {
        let active = true;
        Promise.all([getTrashPhotos(), getAlbums()])
            .then(([deletedPhotos, ownAlbums]) => {
                if (!active) return;
                setPhotos(deletedPhotos);
                setAlbums(ownAlbums);
                setSelectedAlbums(Object.fromEntries(deletedPhotos.map(photo => [photo.id,
                    ownAlbums.some(album => album.id === photo.albumId) ? String(photo.albumId) : ''])));
            })
            .catch(err => { if (active) setError(err.message); })
            .finally(() => { if (active) setLoading(false); });
        return () => { active = false; };
    }, [reload]);

    async function restore(photo) {
        const albumId = selectedAlbums[photo.id];
        if (!albumId) {
            setError('Izberi album za obnovitev fotografije.');
            return;
        }
        setBusy(photo.id);
        setError('');
        setMessage('');
        try {
            await restorePhoto(photo.id, Number(albumId));
            setPhotos(previous => previous.filter(item => item.id !== photo.id));
            setMessage('Fotografija je obnovljena v izbrani album.');
        } catch (err) {
            setError(err.message);
        } finally {
            setBusy(null);
        }
    }

    function refresh() {
        setLoading(true);
        setError('');
        setMessage('');
        setReload(previous => previous + 1);
    }

    return <main className="trash-page">
        <h1>Koš</h1>
        <p>Fotografije lahko obnoviš v 30 dneh po izbrisu. Nato se dokončno izbrišejo.</p>
        <p>Obnovljena fotografija se ne objavi ponovno na javni strani.</p>
        <button onClick={refresh} disabled={loading || busy !== null}>Osveži koš</button>
        {loading && <p role="status">Nalaganje koša …</p>}
        {error && <p role="alert">{error}</p>}
        {message && <p role="status">{message}</p>}
        {!loading && !error && photos.length === 0 && <p>Koš je prazen.</p>}
        {!loading && photos.length > 0 && albums.length === 0 &&
            <p>Za obnovitev najprej <Link to="/">ustvari album</Link>.</p>}
        {!loading && <div className="trash-grid">
            {photos.map(photo => <article className="trash-card" key={photo.id}>
                <img src={getTrashPhotoUrl(photo.id)} alt={photo.title || photo.filename} />
                <h2>{photo.title || photo.filename}</h2>
                <p>Izbrisano: {new Date(photo.deletedAt).toLocaleString('sl-SI')}</p>
                <p>Rok za obnovitev: {new Date(photo.expiresAt).toLocaleString('sl-SI')}</p>
                <label htmlFor={`restore-album-${photo.id}`}>Obnovi v album</label>
                <select id={`restore-album-${photo.id}`} value={selectedAlbums[photo.id] || ''}
                    disabled={busy !== null || albums.length === 0}
                    onChange={event => setSelectedAlbums(previous => ({ ...previous, [photo.id]: event.target.value }))}>
                    <option value="">Izberi album</option>
                    {albums.map(album => <option key={album.id} value={album.id}>{album.title}</option>)}
                </select>
                <button onClick={() => restore(photo)} disabled={busy !== null || albums.length === 0}>
                    {busy === photo.id ? 'Obnavljanje …' : 'Obnovi'}
                </button>
            </article>)}
        </div>}
    </main>;
}
