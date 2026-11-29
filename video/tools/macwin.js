// osascript -l JavaScript macwin.js hide|show <app name>
function run(argv) {
  ObjC.import('AppKit');
  var apps = $.NSWorkspace.sharedWorkspace.runningApplications.js;
  var n = 0;
  apps.forEach(function (a) {
    if (a.localizedName.js === argv[1]) { argv[0] === 'hide' ? a.hide : a.unhide; n++; }
  });
  return n + ' ' + argv[0];
}
