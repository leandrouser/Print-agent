D'Lara Print Agent
Agente de impressão local para a estação de venda.
Recebe o cupom via HTTP e envia os comandos ESC/POS para a Bematech MP4200HS via USB.

Estrutura
print-agent/
src/                          ← Código Java Spring Boot
installer/
setup.iss                   ← Script Inno Setup
print-agent-service.xml     ← Config WinSW (serviço Windows)
winsw/                      ← Colocar aqui o WinSW-x64.exe

Build
bash# Na raiz do módulo print-agent
mvn clean package -DskipTests
# Gera: target/print-agent-1.0.0.jar

Gerar o instalador .exe

Instalar o Inno Setup
Baixar o WinSW-x64.exe e colocar em installer/winsw/
Fazer o build do JAR (mvn package)
Abrir o installer/setup.iss no Inno Setup e compilar
O arquivo PrintAgentSetup.exe será gerado na pasta installer/Output/


Instalação na estação

Instalar o driver USB da Bematech MP4200HS
Executar PrintAgentSetup.exe como administrador
O instalador vai:

Verificar se o Java está instalado (abre link para download se não estiver)
Copiar o JAR para C:\PrintAgent\
Registrar o serviço Windows (sobe automático com o Windows)
Iniciar o serviço




Configurar o nome da impressora
Após instalar, acesse:
GET http://localhost:9100/imprimir/impressoras
Isso retorna a lista de impressoras instaladas no Windows.
Copie o nome exato da Bematech e atualize em:
C:\PrintAgent\application.properties
printer.name=NOME_EXATO_AQUI
Reinicie o serviço:
cmdnet stop DlaraPrintAgent
net start DlaraPrintAgent

Endpoint
POST http://localhost:9100/imprimir
Content-Type: application/json

{
"numeroVenda": 1042,
"dataHora": "2026-03-22T14:35:00",
"cliente": {
"nome": "Maria da Silva",
"telefone": "(81) 99999-9999"
},
"itens": [
{
"sequencia": 1,
"descricao": "Jogo de Cama Casal",
"nomeBordado": "Floral",
"quantidade": 2,
"valorTotal": 198.00
}
],
"subtotal": 198.00,
"desconto": 0.00,
"total": 198.00,
"pagamentos": [
{ "forma": "DINHEIRO", "valor": 200.00 }
],
"troco": 2.00
}

Logs
Disponíveis em C:\PrintAgent\logs\