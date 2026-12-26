local pasta, base, token, pct = arg[1], arg[2], arg[3], tonumber(arg[4])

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

local pedidos = 0
local http = {}
function http.request(p)
    pedidos = pedidos + 1
    if p.url:find("signInWithPassword", 1, true) then
        p.sink("{}")
        return 1, 200, {}
    end
    local arq = os.tmpname()
    local f = io.open(arq, "w")
    f:write(p.source())
    f:close()
    local url = p.url:gsub("https://firestore.googleapis.com", base)
    local c = io.popen(("curl -s -w '\\n%%{http_code}' -H 'Authorization: %s' -H 'Content-Type: application/json' --data-binary @%s '%s'")
        :format(p.headers.Authorization, arq, url))
    local saida = c:read("*a")
    c:close()
    os.remove(arq)
    p.sink(saida)
    return 1, tonumber(saida:match("(%d+)$")), {}
end

modulo("datastorage", { getSettingsDir = function() return pasta end })
modulo("luasettings", Ajustes)
modulo("ui/widget/infomessage", {})
modulo("json", { encode = json, decode = function() return { idToken = token } end })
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

local Corrida = dofile("kindle/corrida.koplugin/main.lua")
local c = setmetatable({
    ui = {
        menu = { registerToMainMenu = function() end },
        document = {
            info = {},
            hasPageMapDocumentProvided = function() return true end,
            isPageMapDocumentProvided = function() return true end,
            getPageMap = function() return { { label = "xii" }, { label = "1" }, { label = "374" }, { label = "capa" } } end,
        },
        rolling = { getLastPercent = function() return pct end },
        doc_props = { display_title = "Jogos Vorazes" },
        doc_settings = { readSetting = function() return "0a1b2c" end },
    },
}, Corrida)
c:init()
c:onNetworkDisconnecting()
c:onSuspend()
c:onCloseDocument()
assert(pedidos == 2, "repetiu o envio: " .. pedidos)
assert(not next(c.fila.data.livros), "a fila não esvaziou")
