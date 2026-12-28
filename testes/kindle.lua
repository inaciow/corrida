local pasta, base, token, pct, md5, esperados = arg[1], arg[2], arg[3], tonumber(arg[4]), arg[5], tonumber(arg[6])

local function modulo(nome, valor) package.preload[nome] = function() return valor end end

local Ajustes = {}
Ajustes.__index = Ajustes
function Ajustes:open(arq)
    local ok, dados = pcall(dofile, arq)
    return setmetatable({ arq = arq, data = ok and dados or {} }, Ajustes)
end
function Ajustes:readSetting(c, padrao)
    if self.data[c] == nil then self.data[c] = padrao end
    return self.data[c]
end
function Ajustes:saveSetting(c, v) self.data[c] = v end
local function lua(v)
    if type(v) ~= "table" then return type(v) == "string" and ("%q"):format(v) or tostring(v) end
    local t = {}
    for c, x in pairs(v) do t[#t + 1] = ("[%q]=%s"):format(c, lua(x)) end
    return "{" .. table.concat(t, ",") .. "}"
end
function Ajustes:flush()
    local f = io.open(self.arq, "w")
    f:write("return ", lua(self.data))
    f:close()
end

local function json(v)
    if type(v) == "table" then
        local t = {}
        if v[1] ~= nil then
            for _, x in ipairs(v) do t[#t + 1] = json(x) end
            return "[" .. table.concat(t, ",") .. "]"
        end
        for c, x in pairs(v) do t[#t + 1] = ("%q:%s"):format(c, json(x)) end
        return "{" .. table.concat(t, ",") .. "}"
    end
    return type(v) == "string" and ("%q"):format(v) or tostring(v)
end

local LE = [[
import json, sys
def lua(v):
    if isinstance(v, dict): return '{' + ','.join('[%s]=%s' % (json.dumps(c), lua(x)) for c, x in v.items()) + '}'
    if isinstance(v, list): return '{' + ','.join(map(lua, v)) + '}'
    if isinstance(v, bool): return str(v).lower()
    return 'nil' if v is None else json.dumps(v, ensure_ascii=False)
print('return ' + lua(json.load(open(sys.argv[1]))))
]]

local function le(texto)
    local arq = os.tmpname()
    local f = io.open(arq, "w")
    f:write((texto:gsub("\n%d+$", "")))
    f:close()
    local c = io.popen(("python3 -c '%s' %s"):format(LE:gsub("'", "'\\''"), arq))
    local saida = c:read("*a")
    c:close()
    os.remove(arq)
    return assert(loadstring(saida))()
end

local pedidos = 0
local http = {}
function http.request(p)
    pedidos = pedidos + 1
    if p.url:find("signInWithPassword", 1, true) then
        p.sink(json{ idToken = token })
        return 1, 200, {}
    end
    local arq = os.tmpname()
    local f = io.open(arq, "w")
    f:write(p.source() or "")
    f:close()
    local url = p.url:gsub("https://firestore.googleapis.com", base)
    local c = io.popen(("curl -s -X %s -w '\\n%%{http_code}' -H 'Authorization: %s' -H 'Content-Type: application/json' --data-binary @%s '%s'")
        :format(p.method, p.headers.Authorization, arq, url))
    local saida = c:read("*a")
    c:close()
    os.remove(arq)
    p.sink(saida)
    return 1, tonumber(saida:match("(%d+)$")), {}
end

modulo("datastorage", { getSettingsDir = function() return pasta end })
modulo("luasettings", Ajustes)
modulo("ui/widget/infomessage", {})
modulo("json", { encode = json, decode = le })
modulo("ui/network/manager", { isWifiOn = function() return true end, isOnline = function() return true end })
modulo("ui/uimanager", { scheduleIn = function(_, _, f) f() end })
modulo("ui/widget/container/widgetcontainer", { extend = function(_, o) o.__index = o return o end })
modulo("socket.http", http)
modulo("logger", { warn = function(...) print("aviso", ...) end })
modulo("ltn12", {
    source = { string = function(s) return function() return s end end },
    sink = { table = function(t) return function(s) t[#t + 1] = s end end },
})
modulo("socket", { skip = function(n, ...) return select(n + 1, ...) end })
modulo("socketutil", { set_timeout = function() end, reset_timeout = function() end })

local lista = { { label = "xii" }, { label = "1" }, { label = "374" }, { label = "capa" } }
local livro = { telas = 900, letras = 560000, lista = lista }
local Corrida = dofile("kindle/corrida.koplugin/main.lua")
local c = setmetatable({
    ui = {
        menu = { registerToMainMenu = function() end },
        document = {
            info = {},
            getPageCount = function() return livro.telas end,
            getPageXPointer = function(_, n) return n end,
            getTextFromXPointers = function() return ("é"):rep(livro.letras) end,
            hasPageMapDocumentProvided = function() return livro.lista ~= nil end,
            isPageMapDocumentProvided = function() return livro.lista ~= nil end,
            getPageMap = function() return livro.lista end,
        },
        rolling = { getLastPercent = function() return pct end },
        doc_props = { display_title = "Jogos Vorazes" },
        doc_settings = { readSetting = function() return md5 end },
    },
}, Corrida)
for _, x in ipairs{
    { telas = 900, letras = 560000, lista = lista, total = 374 },
    { telas = 900, letras = 560000, total = 374 },
    { telas = 350, letras = 600000, total = 400 },
    { telas = 1226, letras = 600000, total = 400 },
    { telas = 900, letras = 600000, lista = { { label = "1" }, { label = "12" } }, total = 400 },
    { telas = 900, letras = 600000, lista = { { label = "i" } }, total = 400 },
    { telas = 180, letras = 0, total = 180 },
} do
    livro = x
    assert(c:paginas() == x.total, ("esperava %d, veio %s"):format(x.total, tostring(c:paginas())))
end
livro = { telas = 900, letras = 560000, lista = lista }
c:init()
c:onNetworkDisconnecting()
c:onSuspend()
c:onCloseDocument()
assert(pedidos == esperados, "repetiu o envio: " .. pedidos)
assert(not next(c.fila.data.livros), "a fila não esvaziou")
