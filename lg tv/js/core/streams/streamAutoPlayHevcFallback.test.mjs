import test from "node:test";
import assert from "node:assert/strict";

import {
  STREAM_AUTO_PLAY_MODE,
  selectAutoPlayStream
} from "./streamAutoPlaySelector.js";

test("FIRST_STREAM skips HEVC streams when the runtime cannot decode HEVC", () => {
  const streams = [
    { name: "1080p HEVC", title: "Movie_1080p_HEVC_x265.mkv", url: "https://cdn.test/hevc.mp4" },
    { name: "1080p H.264", title: "Movie.1080p.WEB-DL.x264.mp4", url: "https://cdn.test/h264.mp4" }
  ];

  assert.equal(
    selectAutoPlayStream(streams, {
      mode: STREAM_AUTO_PLAY_MODE.FIRST_STREAM,
      hevcSupported: false
    })?.url,
    "https://cdn.test/h264.mp4"
  );
  assert.equal(
    selectAutoPlayStream(streams, {
      mode: STREAM_AUTO_PLAY_MODE.FIRST_STREAM,
      hevcSupported: true
    })?.url,
    "https://cdn.test/hevc.mp4"
  );
});

test("FIRST_STREAM falls back to HEVC if every stream is HEVC", () => {
  const streams = [
    { name: "4K H265", title: "Movie.2160p.H265.mkv", url: "https://cdn.test/hevc1.mp4" }
  ];
  assert.equal(
    selectAutoPlayStream(streams, {
      mode: STREAM_AUTO_PLAY_MODE.FIRST_STREAM,
      hevcSupported: false
    })?.url,
    "https://cdn.test/hevc1.mp4"
  );
});

test("REGEX_MATCH prefers non-HEVC match when HEVC cannot be decoded", () => {
  const streams = [
    { name: "1080p", title: "Movie 1080p x265", url: "https://cdn.test/hevc.mp4" },
    { name: "1080p", title: "Movie 1080p x264", url: "https://cdn.test/h264.mp4" }
  ];
  assert.equal(
    selectAutoPlayStream(streams, {
      mode: STREAM_AUTO_PLAY_MODE.REGEX_MATCH,
      regexPattern: "1080p",
      hevcSupported: false
    })?.url,
    "https://cdn.test/h264.mp4"
  );
});
