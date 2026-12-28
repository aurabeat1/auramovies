/* Keep injected code ES5: it runs on the TV service runtimes. */
// Some live servers sign every segment path again on each playlist refresh.
// ExoPlayer matches segments by media sequence; Samsung AVPlay matches them by
// address, so it takes segments it already played for new ones and replays them
// (#2340). Keep the first address given to each media sequence of a playlist.
// The same playlist address can also be answered in turn by two servers with
// their own numbering. Mixing them replays scenes and breaks the decoder, so
// stay with one server and repeat its last playlist while the other answers.
// Reopening the channel starts a new key, so a server that is gone is left then.
module.exports = function patchStableLiveSegments(source) {
  if (source.indexOf("/* AURAMOVIES_STABLE_LIVE_SEGMENTS */") >= 0) return source;
  function replaceOnce(target, replacement) {
    var index = source.indexOf(target);
    if (index < 0 || source.indexOf(target, index + target.length) >= 0) {
      throw new Error("Unsupported media proxy playlist layout: " + target.slice(0, 60));
    }
    source = source.slice(0, index) + replacement + source.slice(index + target.length);
  }
  replaceOnce(
    "function getParserStream(virtualRoot,dest){",
    [
      "/* AURAMOVIES_STABLE_LIVE_SEGMENTS */",
      "var auramoviesLivePlaylists=[];",
      "function auramoviesLivePlaylist(key,sequence){",
      "var entry=auramoviesLivePlaylists.filter(function(item){return item.key===key})[0];",
      // shortcut: a slow server can skip segments, so up to 30 missing ones still
      // count as the same server; compare content if two servers get that close.
      "var follows=entry&&sequence>=entry.sequence&&sequence<=entry.next+30;",
      "if(entry&&!follows&&entry.text)return{repeat:entry.text};",
      "if(!follows){",
      "auramoviesLivePlaylists=auramoviesLivePlaylists.filter(function(item){return item.key!==key}).slice(-3);",
      "entry={key:key,lines:{},next:sequence};auramoviesLivePlaylists.push(entry)}",
      "entry.sequence=sequence;",
      "Object.keys(entry.lines).forEach(function(old){if(Number(old)<sequence)delete entry.lines[old]});",
      "return entry}",
      "function getParserStream(virtualRoot,dest,auramoviesPlaylistKey){var auramoviesPlaylist=null,auramoviesSequence=0,auramoviesOutput=\"\";"
    ].join("")
  );
  replaceOnce(
    'if(!line.startsWith("#")&&line.length>0)return parseUrl(line);',
    [
      "var auramoviesMediaSequence=/^#EXT-X-MEDIA-SEQUENCE:\\s*(\\d+)/.exec(line);",
      "if(auramoviesMediaSequence){auramoviesSequence=Number(auramoviesMediaSequence[1]);auramoviesPlaylist=auramoviesLivePlaylist(auramoviesPlaylistKey,auramoviesSequence)}",
      'if(!line.startsWith("#")&&line.length>0){',
      "if(!auramoviesPlaylist||auramoviesPlaylist.repeat)return parseUrl(line);",
      "var auramoviesKey=auramoviesSequence++;auramoviesPlaylist.next=Math.max(auramoviesPlaylist.next,auramoviesSequence);",
      "return auramoviesPlaylist.lines[auramoviesKey]||(auramoviesPlaylist.lines[auramoviesKey]=parseUrl(line))}"
    ].join("")
  );
  // The choice needs the media sequence, so the playlist is sent once complete.
  replaceOnce(
    "lines.forEach((function(line){push(parseLine(line)+eol)}))",
    "lines.forEach((function(line){auramoviesOutput+=parseLine(line)+eol}))"
  );
  replaceOnce("var push=this.push.bind(this);", "");
  replaceOnce(
    "done(null,parseLine(partialLine))",
    [
      "auramoviesOutput+=parseLine(partialLine);",
      "if(auramoviesPlaylist){if(auramoviesPlaylist.repeat)auramoviesOutput=auramoviesPlaylist.repeat;else auramoviesPlaylist.text=auramoviesOutput}",
      // Node 4 ignores data given to the flush callback.
      "this.push(auramoviesOutput),done()"
    ].join("")
  );
  replaceOnce(
    "result.body.pipe(getParserStream(virtualRoot,dest))",
    "result.body.pipe(getParserStream(virtualRoot,dest,req.originalUrl))"
  );
  return source;
};
