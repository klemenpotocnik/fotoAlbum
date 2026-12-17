import { apiFetch } from './api';

export async function getAlbumJourney(albumId) {
    const response = await apiFetch(`/api/albums/${encodeURIComponent(albumId)}/journey`);
    const photos = await response.json();
    if (!Array.isArray(photos)) {
        throw new Error('Podatki potovanja niso v pričakovani obliki.');
    }
    return photos;
}
