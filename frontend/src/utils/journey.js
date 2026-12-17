export function hasLocation(photo) {
    return Number.isFinite(photo.latitude) && Number.isFinite(photo.longitude)
        && Math.abs(photo.latitude) <= 90 && Math.abs(photo.longitude) <= 180;
}

export function hasDate(photo) {
    return typeof photo.dateTaken === 'string' && photo.dateTaken.trim() !== ''
        && Number.isFinite(Date.parse(photo.dateTaken));
}

export function timelinePhotos(photos) {
    return photos.filter(hasDate).sort((a, b) =>
        Date.parse(a.dateTaken) - Date.parse(b.dateTaken) || a.id - b.id);
}

export function routePhotos(photos) {
    return timelinePhotos(photos).filter(hasLocation);
}

export function journeyName(photo) {
    return photo.displayName?.trim() || 'Fotografija';
}
