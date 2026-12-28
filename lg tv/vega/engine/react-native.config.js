module.exports = {
  dependency: {
    platforms: {
      kepler: {
        autolink: {
          AuramoviesEngine: {
            libraryName: "libAuramoviesEngine.so",
            linkDynamic: true,
            provider: "application",
            components: [],
            turbomodules: ["AuramoviesEngine"]
          }
        }
      }
    }
  }
};
