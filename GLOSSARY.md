# Album Catalog

The single bounded context of this app: a remotely published catalog of album items that people can browse, favorite, and inspect, including while offline.

## Catalog

**Album**:
One entry in the **Catalog**: an **Album ID**, an **Album Grouping ID**, a title, a full-size image URL, and a thumbnail URL.
_Avoid_: Photo, track, image, item

**Album Grouping**:
A numbered set to which **Albums** belong, identified by an **Album Grouping ID**. The interface presents it as "Album #N".
_Avoid_: Album, collection, track group

**Album ID**:
The identifier unique to one **Album**.
_Avoid_: Item ID, photo ID, track ID

**Album Grouping ID**:
The identifier shared by every **Album** in the same **Album Grouping**.
_Avoid_: Album ID, collection ID

**Catalog**:
The complete set of **Albums** published by the **Catalog Source** at a point in time.
_Avoid_: List, feed, dataset, inventory

**Catalog Source**:
The public remote document that publishes the **Catalog**.
_Avoid_: API, backend, server

## Freshness and offline

**Catalog Cache**:
The locally persisted **Catalog** available without a network connection and after an app restart.
_Avoid_: Database, offline store, download

**Refresh**:
Replacing the **Catalog Cache** with the latest published **Catalog**.
_Avoid_: Sync, update, reload, fetch

**Stale**:
Describes a **Catalog Cache** that the most recent **Refresh** could not update, so it may differ from the latest **Catalog**.
_Avoid_: Dirty, outdated, invalid

**Offline-first**:
The product behavior of showing the **Catalog Cache** and **Favorites** immediately, with **Refresh** happening opportunistically.
_Avoid_: Offline mode, offline support

## Favorites

**Favorite**:
An **Album** the user has marked to keep, identified by its **Album ID**.
_Avoid_: Bookmark, like, star, saved item

**Favorited**:
Describes an **Album** whose **Album ID** is recorded as a **Favorite**.
_Avoid_: Starred, liked, saved
