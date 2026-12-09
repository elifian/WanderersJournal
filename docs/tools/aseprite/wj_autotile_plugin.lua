-- Registers View > WJ Autotile Preview; WJ_PREVIEW_AUTORUN=1 opens it for the first sprite once the UI is up.
local function open(plugin)
  dofile(app.fs.joinPath(plugin.path, "wj_autotile_preview.lua"))
end

function init(plugin)
  plugin:newCommand{ id = "WjAutotilePreview", title = "WJ Autotile Preview", group = "view_controls", onclick = function() open(plugin) end }
  if not os.getenv("WJ_PREVIEW_AUTORUN") or not app.isUIAvailable then return end
  local timer
  timer = Timer{ interval = 0.5, ontick = function()
    if not app.sprite then return end
    timer:stop()
    open(plugin)
  end }
  timer:start()
end

function exit(plugin)
end
