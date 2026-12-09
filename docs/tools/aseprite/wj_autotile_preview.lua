-- Wanderer's Journal autotile preview for Aseprite.
-- View > WJ Autotile Preview opens a small window that draws test maps from the active tile sheet
-- (4x6 quarters, e.g. 32x48) with the same quarter picking as the journal map, follows the active tab
-- and redraws on every edit; resize the window to zoom.
-- '#' cells use the active sheet, 'n' cells another open sheet picked as neighbour, '.' is paper.
-- A "<name>_fill.png" next to the sheet replaces FULL quarters, as in the mod.
-- "Seams" shows the sheet itself against its variants (the sheets in its folder whose names differ only
-- by trailing digits, swamp.png, swamp2.png...), as TileTextures picks them: red pixels on chunk seams keep
-- a variant from mixing at all, orange pixels on other quarter edges keep it out of chunks next to other tiles.
-- Batch check: aseprite -b sheet.png --script-param out=preview.png --script wj_autotile_preview.lua

local PAPER = Color{ r = 240, g = 225, b = 200 }
local SAME_COLOUR = 24
local SEAM_CONFLICT = Color{ r = 255, g = 0, b = 0 }
local EDGE_CONFLICT = Color{ r = 255, g = 160, b = 0 }

local MAPS = {
  ["Shapes"] = {
    "..........................",
    ".#....##....###....####...",
    "......##....###....####...",
    ".#..........###....##.#...",
    ".#..#.#............####...",
    ".#...#.....#####..........",
    "....#.#....#...#...##.##..",
    "...........#.#.#...##.##..",
    ".###.......#...#..........",
    "...........#####...#.#.#..",
    ".###.......................",
    ".#.#..##..##........#.#...",
    ".###...####.................",
    "..........................",
  },
  ["Coast"] = {
    "..........................",
    "..####........#####.......",
    ".#######....##########....",
    ".########..############...",
    "..#######..###..#######...",
    "...######...##.#.######...",
    "....#####......#######....",
    ".....####....#########....",
    "..#..#####..##########.#..",
    ".....######.##########....",
    "....########.#########....",
    "...##########.########....",
    "..#############.#####.....",
    "..........................",
  },
  ["Neighbour"] = {
    "..........................",
    ".########nnnnnnnn.........",
    ".########nnnnnnnn..####...",
    ".########nnnnnnnn..#nn#...",
    ".####nnnnnnnn####..#nn#...",
    ".####nnnnnnnn####..####...",
    ".########nnnnnnnn.........",
    ".#n#n#n#n........nnnn.....",
    ".n#n#n#n#.......n####n....",
    ".#n#n#n#n.......n####n....",
    ".................nnnn.....",
    ".##nn##nn##nn##...........",
    ".##nn##nn##nn##...........",
    "..........................",
  },
}
local MAP_NAMES = { "Shapes", "Coast", "Neighbour", "Seams" }

-- Quarter picking, mirrors Autotile.shape / sheetColumn / sheetRow.
local function quarterCell(same, side, vertical, diagonal, farSide, farVertical, pu, pv)
  local shape = "convex"
  if same(side) then shape = "horizontal" end
  if same(vertical) then
    shape = shape == "horizontal" and "concave" or "vertical"
    if shape == "concave" and same(diagonal) then shape = "full" end
  end
  if shape == "convex" and not same(farVertical) and not same(farSide) then shape = "single" end
  local column, row
  if shape == "single" then column, row = pu, pv
  elseif shape == "concave" then column, row = 2 + pu, pv
  elseif shape == "convex" then column, row = pu * 3, 2 + pv * 3
  elseif shape == "vertical" then column, row = pu * 3, 4 - pv
  elseif shape == "horizontal" then column, row = 2 - pu, 2 + pv * 3
  else column, row = 2 - pu, 4 - pv end
  return shape, column, row
end

local function flatten(sprite, frame)
  local image = Image(sprite.width, sprite.height, ColorMode.RGB)
  image:drawSprite(sprite, frame or 1)
  return image
end

local function loadImage(path)
  if not path or path == "" or not app.fs.isFile(path) then return nil end
  local file = Image{ fromFile = path }
  local image = Image(file.width, file.height, ColorMode.RGB)
  image:drawImage(file, Point(0, 0))
  return image
end

-- An open tab wins over the file on disk, so unsaved fill edits show up too.
local function openOrLoad(path)
  for _, each in ipairs(app.sprites) do
    if each.filename == path then return flatten(each, 1) end
  end
  return loadImage(path)
end

local function fillPath(sheetPath)
  return app.fs.filePathAndTitle(sheetPath) .. "_fill.png"
end

local function quarters(image)
  local size = image.width // 4
  local parts = {}
  for row = 0, 5 do
    for column = 0, 3 do
      parts[row * 4 + column] = Image(image, Rectangle(column * size, row * size, size, size))
    end
  end
  return parts, size
end

local function drawTile(out, sheet, fill, size, rows, x, z, symbol)
  local function at(cx, cz)
    local line = rows[cz + 1]
    if not line then return "." end
    local cell = line:sub(cx + 1, cx + 1)
    return cell == "" and "." or cell
  end
  local function same(cell) return cell == symbol end
  for pv = 0, 1 do
    for pu = 0, 1 do
      local dx = pu == 0 and -1 or 1
      local dz = pv == 0 and -1 or 1
      local shape, column, row = quarterCell(same, at(x + dx, z), at(x, z + dz), at(x + dx, z + dz), at(x - dx, z), at(x, z - dz), pu, pv)
      local part
      if shape == "full" and fill then
        local fx = (x * 2 + pu) % fill.columns
        local fz = (z * 2 + pv) % fill.rows
        part = fill.parts[fz * fill.columns + fx]
      else
        part = sheet[row * 4 + column]
      end
      out:drawImage(part, Point((x * 2 + pu) * size, (z * 2 + pv) * size))
    end
  end
end

local function fillParts(image, size)
  if not image or size == 0 or image.width % size ~= 0 or image.height % size ~= 0 then return nil end
  local fill = { columns = image.width // size, rows = image.height // size, parts = {} }
  for row = 0, fill.rows - 1 do
    for column = 0, fill.columns - 1 do
      fill.parts[row * fill.columns + column] = Image(image, Rectangle(column * size, row * size, size, size))
    end
  end
  return fill
end

-- Columns and rows that meet the next chunk of the same tile, as in TileObjects.seamsMatch.
local function onSeam(x, y, size)
  return x == 2 * size - 1 or x == 2 * size or x == 4 * size - 1 or y == 0 or y == 2 * size - 1 or y == 4 * size - 1 or y == 4 * size
end

-- Any quarter edge, as in TileObjects.quarterEdgesMatch.
local function onQuarterEdge(x, y, size)
  return x % size == 0 or x % size == size - 1 or y % size == 0 or y % size == size - 1
end

-- Counts differing pixels on chunk seams and on the other quarter edges, marking them in marks.
local function conflicts(image, other, marks)
  local pc = app.pixelColor
  local size = image.width // 4
  local seam, edge = 0, 0
  for y = 0, image.height - 1 do
    for x = 0, image.width - 1 do
      if onQuarterEdge(x, y, size) then
        local a, b = image:getPixel(x, y), other:getPixel(x, y)
        local difference = math.abs(pc.rgbaR(a) - pc.rgbaR(b)) + math.abs(pc.rgbaG(a) - pc.rgbaG(b)) + math.abs(pc.rgbaB(a) - pc.rgbaB(b)) + math.abs(pc.rgbaA(a) - pc.rgbaA(b))
        if (pc.rgbaA(a) ~= 0 or pc.rgbaA(b) ~= 0) and difference > SAME_COLOUR then
          local index = y * image.width + x
          if onSeam(x, y, size) then
            seam = seam + 1
            marks[index] = SEAM_CONFLICT
          else
            edge = edge + 1
            if not marks[index] then marks[index] = EDGE_CONFLICT end
          end
        end
      end
    end
  end
  return seam, edge
end

local function variantPaths(sheetPath)
  local folder = app.fs.filePath(sheetPath)
  local title = app.fs.fileTitle(sheetPath)
  local base = title:gsub("%d+$", "")
  local paths = {}
  for _, name in ipairs(app.fs.listFiles(folder)) do
    local other = app.fs.fileTitle(name)
    if app.fs.fileExtension(name) == "png" and other ~= title and other:gsub("%d+$", "") == base then
      paths[#paths + 1] = app.fs.joinPath(folder, name)
    end
  end
  table.sort(paths)
  return paths
end

local function listed(names)
  return #names > 0 and table.concat(names, ", ") or "none"
end

-- The sheet with conflicting pixels marked, and how each variant mixes with it.
local function seams(sheetImage, sheetPath)
  local marks, everywhere, inside, never = {}, {}, {}, {}
  local ownFill = app.fs.isFile(fillPath(sheetPath))
  for _, path in ipairs(variantPaths(sheetPath)) do
    local other = openOrLoad(path)
    local title = app.fs.fileTitle(path)
    if ownFill or app.fs.isFile(fillPath(path)) then
      never[#never + 1] = title .. " (_fill)"
    elseif other.width ~= sheetImage.width or other.height ~= sheetImage.height then
      never[#never + 1] = title .. " (size)"
    else
      local seam, edge = conflicts(sheetImage, other, marks)
      if seam > 0 then
        never[#never + 1] = title .. " " .. seam .. " px"
      elseif edge > 0 then
        inside[#inside + 1] = title .. " " .. edge .. " px"
      else
        everywhere[#everywhere + 1] = title
      end
    end
  end
  local out = Image(sheetImage)
  for index, colour in pairs(marks) do out:drawPixel(index % out.width, index // out.width, colour) end
  local status = "Everywhere: " .. listed(everywhere) .. "  Inside: " .. listed(inside) .. "  Never: " .. listed(never)
  return out, nil, status
end

-- Renders one map; returns the image, a problem string or nil and a status line or nil.
local function render(sheetImage, sheetPath, neighbourImage, neighbourPath, mapName, useFill, paper)
  if sheetImage.width % 4 ~= 0 or sheetImage.height ~= sheetImage.width // 4 * 6 then
    return nil, "Sheet must be 4x6 quarters (e.g. 32x48), this one is " .. sheetImage.width .. "x" .. sheetImage.height
  end
  if mapName == "Seams" then return seams(sheetImage, sheetPath) end
  local sheet, size = quarters(sheetImage)
  local fill = useFill and fillParts(openOrLoad(fillPath(sheetPath)), size) or nil
  local neighbour, neighbourFill
  if neighbourImage and neighbourImage.width == sheetImage.width and neighbourImage.height == sheetImage.height then
    neighbour = quarters(neighbourImage)
    neighbourFill = useFill and fillParts(openOrLoad(fillPath(neighbourPath)), size) or nil
  end
  local rows = MAPS[mapName]
  local width = 0
  for _, line in ipairs(rows) do width = math.max(width, #line) end
  local out = Image(width * size * 2, #rows * size * 2, ColorMode.RGB)
  out:clear(paper)
  for z = 0, #rows - 1 do
    for x = 0, width - 1 do
      local cell = rows[z + 1]:sub(x + 1, x + 1)
      if cell == "#" then
        drawTile(out, sheet, fill, size, rows, x, z, "#")
      elseif cell == "n" and neighbour then
        drawTile(out, neighbour, neighbourFill, size, rows, x, z, "n")
      end
    end
  end
  return out, nil
end

if not app.isUIAvailable then
  local sprite = app.sprite
  local neighbourPath = app.params.neighbour or ""
  local out, _, status = render(flatten(sprite), sprite.filename, loadImage(neighbourPath), neighbourPath, app.params.map or "Shapes", true, PAPER)
  if status then print(status) end
  out:saveAs(app.params.out or "preview.png")
  return
end

local function isSheet(candidate)
  return candidate ~= nil and candidate.width % 4 == 0 and candidate.height == candidate.width // 4 * 6
end

local NO_NEIGHBOUR = "No neighbour"
local sprite = isSheet(app.sprite) and app.sprite or nil
local neighbour
local options = { map = "Shapes", fill = true, paper = PAPER, neighbour = NO_NEIGHBOUR }
local preview, problem, status
local dialog, listener, neighbourListener, siteListener
-- Image{ fromFile } in render opens a hidden document and fires sitechange; those events are ignored.
local rendering = false

-- A closed tab leaves a dangling sprite reference; only open sprites may be touched.
local function alive(candidate)
  for _, each in ipairs(app.sprites) do
    if each == candidate then return true end
  end
  return false
end

local function release()
  if sprite and alive(sprite) then sprite.events:off(listener) end
  if neighbour and alive(neighbour) then neighbour.events:off(neighbourListener) end
  sprite = nil
  neighbour = nil
end

local function refresh()
  if not dialog then return end
  if sprite and not alive(sprite) then sprite = nil end
  if neighbour and not alive(neighbour) then neighbour = nil end
  if sprite then
    local neighbourImage = neighbour and flatten(neighbour, 1)
    local neighbourPath = neighbour and neighbour.filename or ""
    rendering = true
    preview, problem, status = render(flatten(sprite, 1), sprite.filename, neighbourImage, neighbourPath, options.map, options.fill, options.paper)
    rendering = false
  else
    preview, problem = nil, "Open a tile sheet (4x6 quarters, e.g. 32x48)"
  end
  dialog:repaint()
end

-- Other open sheets, by tab title, offered as the neighbour ground.
local function neighbourChoices()
  local names, sprites = { NO_NEIGHBOUR }, {}
  for _, each in ipairs(app.sprites) do
    if each ~= sprite and isSheet(each) then
      local name = app.fs.fileTitle(each.filename)
      names[#names + 1] = name
      sprites[name] = each
    end
  end
  return names, sprites
end

local function pickNeighbour()
  local names, sprites = neighbourChoices()
  if not sprites[options.neighbour] then options.neighbour = NO_NEIGHBOUR end
  dialog:modify{ id = "neighbour", options = names, option = options.neighbour }
  local chosen = sprites[options.neighbour]
  if chosen == neighbour then return end
  if neighbour and alive(neighbour) then neighbour.events:off(neighbourListener) end
  neighbour = chosen
  if neighbour then neighbourListener = neighbour.events:on("change", refresh) end
end

local function follow(candidate)
  if rendering then return end
  local before = neighbour
  local switched = candidate ~= sprite and isSheet(candidate)
  if switched then
    if sprite and alive(sprite) then sprite.events:off(listener) end
    sprite = candidate
    listener = sprite.events:on("change", refresh)
  end
  pickNeighbour()
  if switched or before ~= neighbour then refresh() end
end

local function paint(event)
  local gc = event.context
  gc.antialias = false
  gc.color = Color{ r = 40, g = 40, b = 40 }
  gc:fillRect(Rectangle(0, 0, gc.width, gc.height))
  if not preview then
    gc.color = Color{ r = 255, g = 160, b = 160 }
    gc:fillText(problem or "", 4, 4)
    return
  end
  -- Canvas units are UI-scaled; steps of 1 / ui_scale keep whole screen pixels per texel, a smaller window shrinks unevenly.
  local ui = app.preferences.general.ui_scale
  local fit = math.min(gc.width / preview.width, gc.height / preview.height)
  local zoom = fit * ui < 1 and fit or math.floor(fit * ui) / ui
  gc:drawImage(preview, Rectangle(0, 0, preview.width, preview.height), Rectangle(0, 0, math.floor(preview.width * zoom), math.floor(preview.height * zoom)))
  if status then
    gc.color = Color{ r = 230, g = 230, b = 230 }
    gc:fillText(status, 4, gc.height - gc:measureText(status).height - 4)
  end
end

local function set(key)
  options[key] = dialog.data[key]
  if key == "neighbour" then pickNeighbour() end
  refresh()
end

dialog = Dialog{ id = "wj_autotile_preview", title = "WJ autotile preview", onclose = function()
  release()
  app.events:off(siteListener)
  dialog = nil
end }
dialog:canvas{ id = "view", width = 208, height = 112, hexpand = true, vexpand = true, onpaint = paint }
dialog:newrow()
dialog:combobox{ id = "map", options = MAP_NAMES, option = options.map, onchange = function() set("map") end }
dialog:combobox{ id = "neighbour", options = { NO_NEIGHBOUR }, option = options.neighbour, onchange = function() set("neighbour") end }
dialog:check{ id = "fill", text = "_fill", selected = options.fill, onclick = function() set("fill") end }
dialog:color{ id = "paper", color = options.paper, onchange = function() set("paper") end }

if sprite then listener = sprite.events:on("change", refresh) end
siteListener = app.events:on("sitechange", function() follow(app.sprite) end)
pickNeighbour()
refresh()
dialog:show{ wait = false }
local bounds = dialog.bounds
dialog.bounds = Rectangle(app.window.width - bounds.width - 48, app.window.height - bounds.height - 48, bounds.width, bounds.height)
