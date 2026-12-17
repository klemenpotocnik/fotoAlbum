import { useEffect, useState } from 'react';
import { categoryLabel } from '../albumCategories';
import { useParams, Link } from 'react-router';
import { getAlbumById } from '../services/albumService';
import { getPhotosByAlbumId, uploadPhotos, deletePhoto, deleteAllPhotos } from '../services/photoService';
import PhotoGallery from '../components/PhotoGallery';
import AlbumJourney from '../components/journey/AlbumJourney';
import PhotoSearchForm from '../components/photos/PhotoSearchForm';
import PhotoUploadModal from '../components/PhotoUploadModal';
import PhotoDeleteModal from '../components/PhotoDeleteModal';
import PhotoDetailsModal from '../components/PhotoDetailsModal';
import '../oblika/AlbumDetails.css';

function AlbumDetails() {
    const { id } = useParams();
    return <AlbumDetailsContent key={id} id={id} />;
}

function AlbumDetailsContent({ id }) {

    const [view, setView] = useState('photos');
    const [album, setAlbum] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    const [photos, setPhotos] = useState([]);
    const [query, setQuery] = useState('');
    const [revision, setRevision] = useState(0);
    const [photosLoading, setPhotosLoading] = useState(true);
    const [photosError, setPhotosError] = useState('');

    const [isUploadModalOpen, setIsUploadModalOpen] = useState(false);

    const [photoToDelete, setPhotoToDelete] = useState(null);
    const [deletingPhoto, setDeletingPhoto] = useState(false);
    const [deleteError, setDeleteError] = useState('');

    const [isDeleteAllOpen, setIsDeleteAllOpen] = useState(false);
    const [deletingAll, setDeletingAll] = useState(false);
    const [deleteAllError, setDeleteAllError] = useState('');

    const [selectedPhotoId, setSelectedPhotoId] = useState(null);

    // Pridobivanje posameznega albuma
    useEffect(() => {
        let active = true;

        const loadAlbum = async () => {
            try {
                const data = await getAlbumById(id);

                if (active) {
                    setAlbum(data);
                    setError('');
                }
            } catch (error) {
                if (active) {
                    setError(error.message);
                }
            } finally {
                if (active) {
                    setLoading(false);
                }
            }
        };

        loadAlbum();

        return () => {
            active = false;
        };
    }, [id]);

    // Pridobivanje fotografij izbranega albuma
    useEffect(() => {
        let active = true;

        const loadPhotos = async () => {
            setPhotosLoading(true);
            setPhotosError('');
            try {
                const data = await getPhotosByAlbumId(id, { q: query });

                if (active) {
                    setPhotos(data);
                    setPhotosError('');
                }
            } catch (error) {
                if (active) {
                    setPhotosError(error.message);
                }
            } finally {
                if (active) {
                    setPhotosLoading(false);
                }
            }
        };

        loadPhotos();

        return () => {
            active = false;
        };
    }, [id, query, revision]);

    if (loading) {
        return <p>Nalaganje albuma...</p>;
    }

    if (error) {
        return <p role="alert">{error}</p>;
    }

    if (!album) {
        return <p>Album ne obstaja.</p>;
    }

    const handleUploadPhotos = async (files) => {
        await uploadPhotos(id, files);
        setRevision(previous => previous + 1);
    };

    const handleDeletePhoto = async () => {
        if (!photoToDelete) return;

        setDeletingPhoto(true);
        setDeleteError('');

        try {
            await deletePhoto(photoToDelete.id);

            setPhotos(prev =>
                prev.filter(photo => photo.id !== photoToDelete.id)
            );

            setPhotoToDelete(null);
        } catch (error) {
            setDeleteError(error.message);
        } finally {
            setDeletingPhoto(false);
        }
    };

    const handleDeleteAllPhotos = async () => {
        setDeletingAll(true);
        setDeleteAllError('');

        try {
            await deleteAllPhotos(id);

            setPhotos([]);
            setIsDeleteAllOpen(false);
        } catch (error) {
            setDeleteAllError(error.message);

            try {
                const remainingPhotos = await getPhotosByAlbumId(id, { q: query });
                setPhotos(remainingPhotos);
            } catch {
                // Keep the original deletion error if refreshing also fails.
            }
        } finally {
            setDeletingAll(false);
        }
    };


    return (
        <main className="album-details">
            <Link className="back-link" to="/">
                ← Nazaj na albume
            </Link>


            <h1>{album.title}</h1>

            <p>{album.description}</p>
            <p>Kategorija: {categoryLabel(album.category)}</p>

            <p>
                Datum ustvarjanja: {album.createdAt}
            </p>

            <div className="album-view-switch" role="group" aria-label="Pogled albuma">
                <button aria-pressed={view === 'photos'} onClick={() => setView('photos')}>Fotografije</button>
                <button aria-pressed={view === 'journey'} onClick={() => setView('journey')}>Potovanje</button>
            </div>

            {view === 'journey' && <AlbumJourney albumId={id} />}
            {view === 'photos' && <>
            <div className="photos-header">
                <h2>Fotografije</h2>

                <div className="photos-actions">
                    <button
                        className="delete-all-photos-button"
                        onClick={() => setIsDeleteAllOpen(true)}
                        disabled={photosLoading || photos.length === 0 || Boolean(query)}
                        title={query ? 'Nejprej počisti iskanje za brisanje vseh fotografij albuma.' : undefined}
                    >
                        Izbriši vse
                    </button>

                    <button onClick={() => setIsUploadModalOpen(true)}>
                        + Dodaj fotografije
                    </button>
                </div>
            </div>

            <PhotoSearchForm onSearch={value => { setQuery(value); setRevision(previous => previous + 1); }} />
            {query && <p>Iskanje: {query}</p>}
            {!photosLoading && !photosError && query && photos.length === 0 && (
                <p>V tem albumu ni fotografij, ki ustrezajo iskanju.</p>
            )}

            {photosLoading && <p>Nalaganje fotografij...</p>}

            {photosError && <p role="alert">{photosError}</p>}

            {!photosLoading && !photosError && (!query || photos.length > 0) && (
                <PhotoGallery
                    photos={photos}
                    onFavoriteChange={updatedPhoto => setPhotos(previous =>
                        previous.map(photo => photo.id === updatedPhoto.id ? updatedPhoto : photo)
                    )}
                    onDelete={setPhotoToDelete}
                    onPhotoClick={setSelectedPhotoId}
                />
            )}

            </>}

            {isUploadModalOpen && (
                <PhotoUploadModal
                    onUpload={handleUploadPhotos}
                    onClose={() => setIsUploadModalOpen(false)}
                />
            )}

            {photoToDelete && (
                <PhotoDeleteModal
                    photo={photoToDelete}
                    deleting={deletingPhoto}
                    error={deleteError}
                    onConfirm={handleDeletePhoto}
                    onCancel={() => {
                        setPhotoToDelete(null);
                        setDeleteError('');
                    }}
                />
            )}

            {isDeleteAllOpen && (
                <PhotoDeleteModal
                    deleteAll={true}
                    deleting={deletingAll}
                    error={deleteAllError}
                    onConfirm={handleDeleteAllPhotos}
                    onCancel={() => {
                        if (deletingAll) return;
                        setIsDeleteAllOpen(false);
                        setDeleteAllError('');
                    }}
                />
            )}

            {selectedPhotoId !== null && (
                <PhotoDetailsModal
                    key={selectedPhotoId}
                    photoId={selectedPhotoId}
                    onPhotoChange={() => setRevision(previous => previous + 1)}
                    onClose={() => setSelectedPhotoId(null)}
                />
            )}

        </main>
    );
}

export default AlbumDetails;


