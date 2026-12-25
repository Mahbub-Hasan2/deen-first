# Performance

No library, font, image, service, timer or network call was added. The database is unchanged (version 6).

- Today is still a lazy list: parts outside the screen are not built.
- The new parts read data that Today had already loaded. The lock's permissions are read when the page comes back to the front, not over and over.
- The timeline is drawn with lines and circles, without images.
- The names of the suggested Adhkar in each language are looked up once, not on every drawing.

| Release | Size, unsigned |
| --- | --- |
| `fdroid` | 5.49 MB |
| `play` | 5.49 MB |

The last size on record before this change was 5.44 MB; the updates from the internet were added in between.

Not measured: frames per second, start time and battery on a real phone. No claim is made about them.
