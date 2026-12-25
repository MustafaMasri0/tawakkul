# Iqama times from a file in this repo

Ministries change iqama times, for Ramadan above all, so the per-country times live in one data file in this public repo. A copy ships in the app, and the app downloads a newer one about once a week when online.

This adds one small download to the offline-first design of ADR 0004. There is still no server of ours, and the request carries nothing about the person. A download that is missing or fails its checks is ignored and the last good copy stays.

## Considered Options

- Only in the app: simpler, but a Ramadan change would need a release and an update in time.
- A prayer times service: covers more places, but sends the person's place to someone else.
