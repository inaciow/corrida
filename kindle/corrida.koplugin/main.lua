local DataStorage = require("datastorage")
local InfoMessage = require("ui/widget/infomessage")
local JSON = require("json")
local LuaSettings = require("luasettings")
local NetworkMgr = require("ui/network/manager")
local UIManager = require("ui/uimanager")
local WidgetContainer = require("ui/widget/container/widgetcontainer")
local http = require("socket.http")
local logger = require("logger")
local ltn12 = require("ltn12")
local socket = require("socket")
local socketutil = require("socketutil")

local LOGIN = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key="
local BANCO = "https://firestore.googleapis.com/v1/projects/%s/databases/(default)/documents"
local LETRAS = 1500
local LETRAS_MIN, LETRAS_MAX = 500, 4000
local LETRAS_POR_TELA = 100

local Corrida = WidgetContainer:extend{
    name = "corrida",
    is_doc_only = true,
}

function Corrida:init()
    local pasta = DataStorage:getSettingsDir()
    self.cfg = LuaSettings:open(pasta .. "/corrida.lua").data
    self.fila = LuaSettings:open(pasta .. "/corrida_fila.lua")
    self.ui.menu:registerToMainMenu(self)
end

function Corrida:addToMainMenu(menu)
    menu.corrida = {
        text = "Corrida: mandar agora",
        sorting_hint = "tools",
        callback = function()
            NetworkMgr:runWhenOnline(function()
                self:anota()
                local ok, erro = self:manda()
                UIManager:show(InfoMessage:new{
                    text = ok and "Placar atualizado." or "Não foi: " .. tostring(erro),
                    timeout = 4,
                })
            end)
        end,
    }
end

function Corrida:paginas()
    local doc = self.ui.document
    local telas = doc:getPageCount()
    if doc.info.has_pages then return telas end
    local texto = doc:getTextFromXPointers(doc:getPageXPointer(1), doc:getPageXPointer(telas)) or ""
    local _, letras = texto:gsub("[^\128-\191]", "")
    if letras < telas * LETRAS_POR_TELA then return telas end
    if doc:hasPageMapDocumentProvided() and doc:isPageMapDocumentProvided() then
        local maior = 0
        for _, p in ipairs(doc:getPageMap()) do
            maior = math.max(maior, tonumber(p.label) or 0)
        end
        if letras >= maior * LETRAS_MIN and letras <= maior * LETRAS_MAX then return maior end
    end
    return math.ceil(letras / LETRAS)
end

function Corrida:anota()
    local md5 = self.ui.doc_settings:readSetting("partial_md5_checksum")
    if not md5 then return end
    local modulo = self.ui.document.info.has_pages and self.ui.paging or self.ui.rolling
    local ate = math.floor(modulo:getLastPercent() * 10000 + 0.5) / 10000
    local id = "k" .. md5
    local enviado = self.fila:readSetting("enviado", {})
    local paginado = self.fila:readSetting("paginado", {})
    if enviado[id] == ate and paginado[id] then return end
    local livros = self.fila:readSetting("livros", {})
    livros[id] = { titulo = self.ui.doc_props.display_title or "Sem título", ate = ate }
    if not paginado[id] then
        local ok, n = pcall(self.paginas, self)
        livros[id].paginas = ok and n or nil
    end
    self.fila:flush()
end

function Corrida:pede(url, corpo, token)
    local texto = corpo and JSON.encode(corpo) or ""
    local saida = {}
    socketutil:set_timeout(4, 8)
    local cod = socket.skip(1, http.request{
        url = url,
        method = corpo and "POST" or "GET",
        headers = {
            ["Content-Type"] = "application/json",
            ["Content-Length"] = tostring(#texto),
            ["Authorization"] = token and "Bearer " .. token,
        },
        source = ltn12.source.string(texto),
        sink = ltn12.sink.table(saida),
    })
    socketutil:reset_timeout()
    if cod ~= 200 then
        logger.warn("Corrida:", cod, table.concat(saida))
        return nil, cod
    end
    return JSON.decode(table.concat(saida))
end

function Corrida:pacote()
    local banco = BANCO:format(self.cfg.projeto)
    local livros, mascara = {}, { "via" }
    for id, l in pairs(self.fila:readSetting("livros", {})) do
        local campos = {
            titulo = { stringValue = l.titulo },
            ate = { doubleValue = l.ate },
            paginas = l.paginas and { doubleValue = l.paginas },
        }
        for campo in pairs(campos) do
            table.insert(mascara, "livros." .. id .. "." .. campo)
        end
        livros[id] = { mapValue = { fields = campos } }
    end
    return banco .. ":commit", {
        writes = { {
            update = {
                name = banco:match("projects/.*") .. "/gente/" .. self.cfg.dono,
                fields = {
                    via = { stringValue = "kindle" },
                    livros = { mapValue = { fields = livros } },
                },
            },
            updateMask = { fieldPaths = mascara },
            updateTransforms = { { fieldPath = "em", setToServerValue = "REQUEST_TIME" } },
            currentDocument = { exists = true },
        } },
    }
end

function Corrida:tiraJaPostos(livros, token)
    local novo = false
    for _, l in pairs(livros) do novo = novo or l.paginas end
    if not novo then return true end
    local eu, erro = self:pede(BANCO:format(self.cfg.projeto) .. "/gente/" .. self.cfg.dono, nil, token)
    if not eu then return false, erro end
    local postos = eu.fields.livros.mapValue.fields or {}
    for id, l in pairs(livros) do
        local campos = postos[id] and postos[id].mapValue.fields or {}
        local n = campos.paginas or {}
        if (tonumber(n.integerValue or n.doubleValue) or 0) > 0 then l.paginas = nil end
    end
    return true
end

function Corrida:manda()
    if not self.cfg.dono then return false, "falta settings/corrida.lua" end
    local livros = self.fila:readSetting("livros", {})
    if not next(livros) then return true end

    local conta, falha = self:pede(LOGIN .. self.cfg.chave, {
        email = self.cfg.email,
        password = self.cfg.senha,
        returnSecureToken = true,
    })
    if not conta then return false, falha end

    local ok, erro = self:tiraJaPostos(livros, conta.idToken)
    if not ok then return false, erro end
    local url, corpo = self:pacote()
    ok, erro = self:pede(url, corpo, conta.idToken)
    if not ok then return false, erro end

    local enviado = self.fila:readSetting("enviado", {})
    local paginado = self.fila:readSetting("paginado", {})
    for id, l in pairs(livros) do
        enviado[id] = l.ate
        paginado[id] = true
    end
    self.fila:saveSetting("livros", {})
    self.fila:flush()
    return true
end

function Corrida:tenta()
    self:anota()
    if NetworkMgr:isWifiOn() and NetworkMgr:isOnline() then
        local ok, erro = pcall(self.manda, self)
        if not ok then logger.warn("Corrida:", erro) end
    end
end

function Corrida:onCloseDocument() self:tenta() end
function Corrida:onSuspend() self:tenta() end
function Corrida:onNetworkDisconnecting() self:tenta() end
function Corrida:onNetworkConnected()
    UIManager:scheduleIn(2, function()
        if self.ui.document then self:tenta() end
    end)
end

return Corrida
