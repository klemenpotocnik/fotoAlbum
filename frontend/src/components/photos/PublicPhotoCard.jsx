import { getPublicPhotoUrl } from '../../services/photoService';
import '../../styles/components/photos/PublicPhotoCard.css';

export default function PublicPhotoCard({ photo, onOpen }) {
    const title = photo.title || 'Brez naslova';

    return (
        <article className="public-photo-card">
            <p>{photo.authorName}</p>
            <button type="button" aria-label={`Prikaži opis fotografije ${title}`} aria-haspopup="dialog"
                onClick={event => onOpen(photo, event.currentTarget)}>
                <img src={getPublicPhotoUrl(photo.id)} alt={title} loading="lazy" />
            </button>
            <h2>{title}</h2>
        </article>
    );
}
