# 020 No store distribution

Removed Firebase App Distribution and TestFlight from the let's-go loop. Deleted `docs/distribution/REQUIRED.md`.

Screen and journey tests stay in the repo and run on an Android emulator or USB phone, and on the iOS Simulator or a USB iPhone. A JVM unit test is not enough for a screen.

Other way that was set aside: keep the upload step and only skip it when credentials are missing. That still left a store channel in the workflow.
