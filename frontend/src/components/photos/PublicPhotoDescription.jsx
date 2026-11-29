import { useEffect, useRef } from 'react';
import '../../styles/components/photos/PublicPhotoDescription.css';

export default function PublicPhotoDescription({ description, onClose }) {
    const dialogRef = useRef(null);

    useEffect(() => {
        dialogRef.current.showModal();
    }, []);

    return (
        <dialog ref={dialogRef} className="public-photo-description" aria-label="Opis fotografije" onClose={onClose}>
            <p>{description || 'Ni opisa'}</p>
            <form method="dialog">
                <button type="submit">Zapri</button>
            </form>
        </dialog>
    );
}
