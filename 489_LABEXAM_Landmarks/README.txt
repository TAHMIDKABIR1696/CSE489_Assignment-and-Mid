1. PROJECT OVERVIEW
------------------------------------------------------------
This is an Android app (Kotlin, XML views) that works with the
faculty-provided REST API to show and manage "Smart Geo-Tagged
Landmarks". Each landmark has a title, latitude/longitude, an image,
and a score that the server computes from visit activity.

The app only uses the provided API. No backend was built or changed.
Every request carries the student key as the "key" query parameter.

The app has a bottom navigation bar with 4 tabs:
  Map | Landmarks | Activity | Add/View


2. FEATURES IMPLEMENTED
------------------------------------------------------------
Landmarks list (tab 2)
  - Shows title, image and score for every landmark.
  - Sort by score (high to low / low to high).
  - Filter by minimum score.
  - Pull down to refresh from the server.
  - Long-press a landmark to soft-delete it, with an UNDO option
    (UNDO calls restore_landmark).

Map view (tab 1)
  - OpenStreetMap (osmdroid), centered on Bangladesh.
  - One marker per landmark.
  - Marker color shows the score: red = low, green = high
    (relative to the lowest and highest score in the data).
  - Tapping a marker opens a details dialog (title, score, visit
    count, average distance, location) with a Visit button.

Visit feature
  - Gets the current GPS location.
  - Saves the visit locally, then sends visit_landmark and receives
    a job_id.
  - A WorkManager worker polls get_job_status in the background
    until the job is "done", then shows the returned distance.
  - Success is shown with a Snackbar; failures with a dialog.

Activity screen (tab 3)
  - Shows recent visits: landmark name, visit time, and distance
    (or its status: waiting, processing, failed).

Add landmark (tab 4)
  - Title, latitude, longitude, and image.
  - Latitude/longitude are filled automatically from GPS.
  - Image is picked with the system Photo Picker and compressed
    to stay under the server's 2 MB limit.
  - Sent as multipart/form-data (as the API requires).

Soft delete handling
  - Deleted landmarks disappear from the list and map.
  - Each refresh replaces the local cache with the server's list,
    so data that changed on the server does not crash the app.

Error handling
  - Success messages use Snackbar.
  - Errors use dialogs.
  - Network and HTTP errors are caught and explained to the user.


3. OFFLINE STRATEGY
------------------------------------------------------------
  - Caching: every successful get_landmarks result is saved in a
    Room database. The screens read only from Room, so landmarks
    still show with no internet.
  - Visit queue: when the user taps Visit, the visit is saved in
    Room first with status QUEUED. This works without internet
    because GPS does not need it.
  - Sync: a WorkManager job with a "network connected" constraint
    sends the queued visits when internet returns. If a call fails
    it retries with exponential backoff (starting at 10 seconds).
  - The queue is stored in the database, so it survives app
    restarts. The app also starts the worker on launch to finish
    anything left over.
  - Map tiles need internet. Offline, markers still appear but the
    background map picture may be blank.


4. ARCHITECTURE USED
------------------------------------------------------------
Repository pattern with Room as the single source of truth.

  UI (Fragments, ViewBinding)
     -> observes LiveData from MainViewModel
  MainViewModel
     -> talks to Repository
  Repository
     -> Room (local database) and Retrofit (remote API)
  VisitSyncWorker (WorkManager)
     -> sends queued visits, polls job status, writes results into
        Room. The UI updates automatically because it observes Room.

Main libraries: Retrofit + Gson + OkHttp, Room, WorkManager, Glide,
osmdroid, Google Play Services Location, Material Components.

Room tables:
  landmarks - cached landmark data
  visits    - offline queue, job tracking and Activity history
              (status: QUEUED -> PENDING -> DONE or FAILED)

Source layout (package com.example.landmarks):
  data/  models, Room database, Retrofit API, repository
  work/  VisitSyncWorker
  util/  location helper, image compression, score colors
  ui/    activity, fragments, adapters, view model


5. CHALLENGES FACED
------------------------------------------------------------
  - Asynchronous visits: the distance is not in the visit_landmark
    response. The result had to be polled with get_job_status in
    the background, so one WorkManager worker handles both the
    offline queue and the polling.
  - Wrong API path: my first calls returned HTTP 404 because the
    request path was wrong. I made the error dialog show the real
    URL and server message, found the mistake, and fixed it so all
    calls use api.php?action=...
  - Multipart upload: create_landmark must be multipart/form-data,
    not JSON, so I used Retrofit @Multipart and compressed the
    image before upload.
  - HTTP 403 when adding a landmark: [FILL IN / UPDATE: describe
    what happened and how it was solved, or that it is still
    unresolved. Be honest.]
  - No history endpoint: visit history is stored locally in Room.
  - [FILL IN: any other problem you really met, for example GPS on
    the emulator or library/Gradle version problems.]

Known limitations:
  - Creating or deleting landmarks needs internet (only visits are
    queued offline).
  - Map tiles are not cached for offline use.
  - [FILL IN: anything else that does not work in your final app.]
