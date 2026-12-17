import test from 'node:test';
import assert from 'node:assert/strict';
import { hasLocation, timelinePhotos, routePhotos, journeyName } from '../src/utils/journey.js';

test('Lokacija sprejme ničelni koordinati in zavrne manjkajoče ali neveljavne', () => {
    assert.equal(hasLocation({ latitude: 0, longitude: 0 }), true);
    for (const photo of [{ latitude: null, longitude: 15 }, { latitude: 91, longitude: 0 },
        { latitude: 0, longitude: -181 }, { latitude: '46', longitude: 15 },
        { latitude: NaN, longitude: 0 }]) assert.equal(hasLocation(photo), false);
});
test('Časovnica razvrsti čas in nato ID, izloči neznan datum in ne spremeni izvirnika', () => {
    const photos = [{ id: 8, dateTaken: '2026-12-02T10:00:00' },
        { id: 4, dateTaken: '2026-12-01T10:00:00' },
        { id: 2, dateTaken: '2026-12-01T10:00:00' }, { id: 1, dateTaken: null },
        { id: 9, dateTaken: 'neveljavno' }];
    assert.deepEqual(timelinePhotos(photos).map(p => p.id), [2, 4, 8]);
    assert.equal(photos[0].id, 8);
});
test('Pot vsebuje le fotografije s časom in koordinatami, tudi ob enakem času', () => {
    const photos = [{ id: 4, dateTaken: '2026-12-01T10:00:00', latitude: 46, longitude: 15 },
        { id: 2, dateTaken: '2026-12-01T10:00:00', latitude: 0, longitude: 0 },
        { id: 3, dateTaken: null, latitude: 46, longitude: 15 },
        { id: 1, dateTaken: '2026-12-01T09:00:00', latitude: null, longitude: null }];
    assert.deepEqual(routePhotos(photos).map(p => p.id), [2, 4]);
});
test('Prazen album vrne prazni časovnico in pot', () => {
    assert.deepEqual(timelinePhotos([]), []);
    assert.deepEqual(routePhotos([]), []);
});
test('Prikazno ime uporabi vrednost API in varno nadomestilo', () => {
    assert.equal(journeyName({ displayName: ' morje.jpg ' }), 'morje.jpg');
    assert.equal(journeyName({ displayName: null }), 'Fotografija');
});
