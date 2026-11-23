# SGCS

API do Sistema de Gestão do Centro Social, feita com Spring Boot, MySQL e autenticação JWT.

## Opção 1: executar tudo com Docker

Essa é a forma mais simples, pois inicia o MySQL e a API juntos.

### 1. Iniciar o projeto

Na pasta do projeto, execute:

```bash
docker compose up --build -d
```

Na primeira execução, o Docker precisa baixar as imagens e as dependências. As próximas execuções são mais rápidas.

### 2. Verificar os serviços

```bash
docker compose ps
```

Os serviços `mysql` e `app` devem aparecer como ativos. A API fica disponível em `http://localhost:8080` e o MySQL usa a porta `3306`.

Para acompanhar os logs da API:

```bash
docker compose logs -f app
```

Pressione `Ctrl+C` para sair dos logs. Isso não desliga os serviços.

## Opção 2: executar a API pelo IntelliJ

Use essa opção quando quiser depurar o código Java pela IDE.

### 1. Iniciar somente o MySQL

```bash
docker compose up -d mysql
```

### 2. Executar a aplicação

No IntelliJ, abra `SgcsApplication.java` e clique em **Run**. A configuração padrão conecta a aplicação ao MySQL em `localhost:3306`.

## Testar a API

### 1. Criar o primeiro administrador

Esse endpoint funciona uma única vez enquanto o banco possuir usuários.

```bash
curl -i -X POST http://localhost:8080/api/auth/setup \
  -H 'Content-Type: application/json' \
  -d '{
    "telefone": "11999999999",
    "cep": "01001000",
    "logradouro": "Praca da Se",
    "numero": "100",
    "bairro": "Se",
    "cidade": "Sao Paulo",
    "estado": "SP",
    "nome": "Administrador de Teste",
    "cpf": "52998224725",
    "dataNascimento": "1990-01-01",
    "email": "admin@teste.local",
    "usuario": "admin",
    "senha": "admin123"
  }'
```

A resposta esperada é `HTTP/1.1 201`.

Se a resposta for `409 Conflict`, o administrador inicial já foi criado. Nesse caso, siga para o login ou apague o banco de desenvolvimento conforme a seção **Parar ou reiniciar**.

### 2. Fazer login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"usuario":"admin","senha":"admin123"}'
```

A resposta contém um campo `token`. Copie seu valor, sem as aspas.

### 3. Consultar as pessoas cadastradas

Substitua `COLE_O_TOKEN_AQUI` pelo token recebido no login:

```bash
curl http://localhost:8080/api/pessoas \
  -H 'Authorization: Bearer COLE_O_TOKEN_AQUI'
```

A resposta esperada é uma lista com o administrador cadastrado.

O CRUD de Pessoas também permite busca, consulta de inativos, reativação e remoção explícita de acesso:

```text
GET    /api/pessoas?busca=&status=true
GET    /api/pessoas/{id}
POST   /api/pessoas/fisicas
PUT    /api/pessoas/fisicas/{id}
DELETE /api/pessoas/fisicas/{id}/acesso
POST   /api/pessoas/juridicas
PUT    /api/pessoas/juridicas/{id}
DELETE /api/pessoas/{id}
PATCH  /api/pessoas/{id}/reativar
```

`busca` pesquisa nome/CPF ou razão social/CNPJ. Somente `ADMINISTRADOR` pode conceder,
alterar ou remover credenciais e perfil. `ATENDIMENTO_GESTAO` e `COLABORADOR` podem
editar os demais dados pessoais; `PROFESSOR_INSTRUTOR` não acessa o CRUD administrativo.

Para Pessoa Física, envie `dataNascimento` quando conhecida. Caso ela seja desconhecida,
envie `dataNascimento: null` e `idadeInformada` com um inteiro maior ou igual a zero. O response
continua expondo somente `idade`: calculada pela data ou preenchida pela idade informada.

## Tipos de despesa

Os endpoints de tipos de despesa exigem JWT e aceitam os perfis `ADMINISTRADOR`,
`ATENDIMENTO_GESTAO` e `COLABORADOR`. O perfil `PROFESSOR_INSTRUTOR` não possui acesso.

```text
GET   /api/tipos-despesa?busca=&status=
GET   /api/tipos-despesa/{id}
POST  /api/tipos-despesa
PUT   /api/tipos-despesa/{id}
PATCH /api/tipos-despesa/{id}/inativar
PATCH /api/tipos-despesa/{id}/reativar
```

`busca` pesquisa parcialmente pelo nome sem diferenciar letras maiúsculas e minúsculas.
`status` aceita `true` ou `false`; quando omitido, a listagem inclui ativos e inativos.
O corpo de cadastro e alteração possui o formato:

```json
{
  "nome": "Contas de consumo",
  "descricao": "Energia elétrica, água e telefonia"
}
```

O nome é obrigatório e único em todo o cadastro. Não existe exclusão física: a
inativação registra `dataInativacao`, e a reativação limpa essa data.

## Despesas fixas

O gerenciamento de despesas exige JWT e aceita os perfis `ADMINISTRADOR`,
`ATENDIMENTO_GESTAO` e `COLABORADOR`. O perfil `PROFESSOR_INSTRUTOR` não possui acesso.

```text
GET   /api/despesas?busca=&tipoDespesaId=&dataVencimentoInicio=&dataVencimentoFim=&status=
GET   /api/despesas/{id}
POST  /api/despesas
PUT   /api/despesas/{id}
PATCH /api/despesas/{id}/inativar
PATCH /api/despesas/{id}/reativar
```

```json
{
  "descricao": "Conta de energia",
  "tipoDespesaId": 3,
  "valor": 350.75,
  "dataVencimento": "2026-11-15",
  "observacoes": "Referente à sede principal"
}
```

Cada vencimento é cadastrado individualmente. Datas vencidas são aceitas e descrições
podem se repetir. Novos vínculos exigem um tipo ativo; despesas históricas continuam
consultáveis quando seu tipo for inativado. O cadastro não gera pagamento, movimento
financeiro ou alteração no caixa. Não existe exclusão física.

## Produtos de cestas básicas

Os endpoints de produtos exigem JWT e aceitam os perfis `ADMINISTRADOR`,
`ATENDIMENTO_GESTAO` e `COLABORADOR`. O perfil `PROFESSOR_INSTRUTOR` não possui acesso.

```text
GET   /api/produtos?busca=&categoria=&status=
GET   /api/produtos/{id}
POST  /api/produtos
PUT   /api/produtos/{id}
PATCH /api/produtos/{id}/inativar
PATCH /api/produtos/{id}/reativar
```

`busca` pesquisa parcialmente pelo nome sem diferenciar letras maiúsculas e minúsculas.
`status` aceita `true` ou `false`; quando omitido, a listagem inclui ativos e inativos.
O corpo de cadastro e alteração possui o formato:

```json
{
  "nome": "Arroz",
  "categoria": "ALIMENTOS",
  "tipoEmbalagem": "PACOTE",
  "embalagemOutra": null,
  "quantidade": 5,
  "unidadeMedida": "KG",
  "descricao": "Arroz tipo 1"
}
```

Categorias aceitas: `ALIMENTOS`, `HIGIENE_PESSOAL`, `LIMPEZA_DOMESTICA` e `OUTROS`.
Os tipos de embalagem são `PACOTE`, `SACO`, `CAIXA`, `GARRAFA`, `FRASCO`, `LATA`,
`POTE`, `BANDEJA`, `ROLO`, `UNIDADE`, `SEM_EMBALAGEM` e `OUTRA`. Quando o tipo for
`OUTRA`, `embalagemOutra` é obrigatório. Quantidade e unidade (`UNIDADE`, `G`, `KG`,
`ML` ou `L`) são opcionais, mas devem ser informadas em conjunto.

A combinação normalizada entre nome e apresentação é única, inclusive entre registros
inativos. Medidas equivalentes, como `1 KG` e `1000 G`, representam a mesma apresentação.
Uma duplicidade retorna `409` e inclui `produtoExistenteId`. Produtos anteriores à V9
continuam consultáveis com categoria e apresentação nulas, mas esses dados deverão ser
completados ao editar. Não existe exclusão física. Estoque, validade e movimentações não
fazem parte deste cadastro.

## Produtos do Brechó

O catálogo do Brechó é independente dos produtos de cestas básicas. Os endpoints
exigem JWT e aceitam os perfis `ADMINISTRADOR`, `ATENDIMENTO_GESTAO` e `COLABORADOR`.

```text
GET   /api/brecho/produtos?busca=&categoria=&status=&disponivel=
GET   /api/brecho/produtos/{id}
POST  /api/brecho/produtos
PUT   /api/brecho/produtos/{id}
PATCH /api/brecho/produtos/{id}/inativar
PATCH /api/brecho/produtos/{id}/reativar
```

Exemplo de cadastro:

```json
{
  "nome": "Camiseta infantil",
  "categoria": "ROUPAS",
  "quantidadeRecebida": 10,
  "tamanho": "8 anos",
  "estadoConservacao": "BOM",
  "descricao": "Cor azul",
  "valorSugerido": 15.00
}
```

As categorias aceitas são `ROUPAS`, `CALCADOS`, `ACESSORIOS`,
`UTILIDADES_DOMESTICAS` e `OUTROS`. O estado de conservação opcional aceita `NOVO`,
`BOM` ou `REGULAR`. A quantidade recebida deve ser inteira e positiva; o valor sugerido
é opcional, mas deve ser positivo quando informado. Produtos com nomes e características
iguais são permitidos.

Enquanto as operações da Estória 18 não existirem, `quantidadeDisponivel` é calculada
com o mesmo valor de `quantidadeRecebida`. O saldo não é armazenado nem editado
separadamente. A inativação é lógica e não existe endpoint de exclusão.

## Oficinas do Projeto Reviver

As consultas de oficinas e turmas aceitam todos os perfis autenticados. Cadastro e
alterações permanecem restritos a `ADMINISTRADOR`, `ATENDIMENTO_GESTAO` e `COLABORADOR`.

```text
GET   /api/oficinas?busca=&status=&participacaoObrigatoria=
GET   /api/oficinas/{id}
POST  /api/oficinas
PUT   /api/oficinas/{id}
PATCH /api/oficinas/{id}/inativar
PATCH /api/oficinas/{id}/reativar
GET   /api/turmas?busca=&oficinaId=&status=
GET   /api/turmas/{id}
GET   /api/oficinas/{oficinaId}/turmas?busca=&status=
GET   /api/oficinas/{oficinaId}/turmas/{turmaId}
POST  /api/oficinas/{oficinaId}/turmas
PUT   /api/oficinas/{oficinaId}/turmas/{turmaId}
PATCH /api/oficinas/{oficinaId}/turmas/{turmaId}/inativar
PATCH /api/oficinas/{oficinaId}/turmas/{turmaId}/reativar
GET   /api/projeto-reviver/instrutores?busca=
```

`busca` pesquisa parcialmente pelo nome sem diferenciar letras maiúsculas e minúsculas.
Os filtros `status` e `participacaoObrigatoria` aceitam `true` ou `false`. O corpo de
cadastro e alteração possui o formato:

```json
{
  "nome": "Artesanato",
  "descricao": "Atividades manuais e produção de peças.",
  "participacaoObrigatoria": false
}
```

O nome da oficina é obrigatório e único em todo o cadastro. A consulta individual e a
listagem expõem a quantidade real de turmas vinculadas.

O corpo de cadastro e edição de turma é:

```json
{
  "identificacao": "Turma A - Manhã",
  "diaSemana": "SEGUNDA_FEIRA",
  "horarioInicio": "09:00",
  "horarioFim": "10:30",
  "instrutorId": 12
}
```

A identificação é única por oficina. O instrutor deve ser um usuário ativo com perfil
`PROFESSOR_INSTRUTOR` e não pode ter outra turma ativa sobreposta no mesmo dia. Uma
oficina com turma ativa não pode ser inativada. `quantidadeParticipantes` é retornada como
`null` enquanto o módulo de Inscrições não existir; depois, será uma contagem derivada das
inscrições válidas, sem criar uma coluna no cadastro de Turma. Não existe exclusão física.
As rotas `/api/turmas` oferecem a consulta geral e o filtro por oficina; cadastro, edição e
alteração de situação continuam usando as rotas aninhadas para preservar o vínculo.

## Agenda

Todos os perfis autenticados podem utilizar a agenda. Cada evento pertence ao usuário
indicado pelo `pessoaId` do JWT. Eventos `PUBLICO` são visíveis para todos; eventos
`PRIVADO` são visíveis somente para o proprietário, inclusive perante administradores.
Somente o proprietário pode editar, inativar ou reativar um evento.

```text
GET   /api/eventos?busca=&tipo=&dataInicio=&dataFim=&status=&visibilidade=
GET   /api/eventos/{id}
POST  /api/eventos
PUT   /api/eventos/{id}
PATCH /api/eventos/{id}/inativar
PATCH /api/eventos/{id}/reativar
```

Exemplo de evento de dia inteiro:

```json
{
  "titulo": "Aniversário do Centro Social",
  "tipo": "DATA_COMEMORATIVA",
  "publicoAlvo": "Comunidade",
  "dataInicio": "2026-11-10",
  "horarioInicio": null,
  "dataFim": "2026-11-10",
  "horarioFim": null,
  "diaInteiro": true,
  "local": "Centro Social",
  "descricao": "Programação comemorativa",
  "visibilidade": "PUBLICO"
}
```

Novos eventos usam o fuso institucional `America/Sao_Paulo` e não podem começar no
passado. Na data atual, um horário inicial informado deve ser posterior ao minuto atual;
eventos sem horário continuam permitidos. `dataFim`, `horarioInicio` e `horarioFim` são
opcionais. A data final ausente assume a inicial, o horário final isolado é inválido e um
intervalo completo deve terminar depois do início. Eventos de dia inteiro podem abranger
várias datas e mantêm os horários nulos.

Títulos são comparados sem diferença de caixa ou espaços repetidos. O mesmo proprietário
pode repetir um título em períodos distintos, mas não pode manter eventos ativos com esse
título em períodos sobrepostos. Intervalos consecutivos são permitidos, eventos inativos
não bloqueiam novos agendamentos e a reativação repete a verificação. Eventos históricos
continuam consultáveis e podem receber correções não temporais. Os filtros de período
retornam eventos que tocam o intervalo consultado, sem expor eventos privados alheios.
Não existe exclusão física.

## Famílias e atendimento de idosas

Os endpoints de Família e de atendimentos exigem JWT e perfil `ADMINISTRADOR` ou
`ATENDIMENTO_GESTAO`.

```text
GET    /api/familias?busca=&status=
GET    /api/familias/{id}
POST   /api/familias
PUT    /api/familias/{id}
PATCH  /api/familias/{id}/inativar
PATCH  /api/familias/{id}/reativar
```

O parâmetro `busca` pesquisa parcialmente o nome da família. `status` aceita
`true` ou `false`. A composição recebe IDs de Pessoas Físicas já cadastradas.

O cadastro contextual da idosa utiliza uma Pessoa Física e registros de Atendimento:

```text
GET    /api/atendimentos?fisicaId={id}
GET    /api/atendimentos/{id}
POST   /api/atendimentos
PUT    /api/atendimentos/{id}
PATCH  /api/atendimentos/{id}/inativar
PATCH  /api/atendimentos/{id}/reativar
```

Em bancos criados antes de Pessoas Físicas sem acesso serem suportadas, a coluna `fisica.usuario`
pode continuar com `NOT NULL`, pois o `ddl-auto=update` não remove essa restrição automaticamente.
Nesse caso, execute uma única vez:

```sql
ALTER TABLE fisica MODIFY COLUMN usuario VARCHAR(255) NULL;
```

## Modelos de cesta básica

O gerenciamento de modelos e composições exige JWT com perfil `ADMINISTRADOR`,
`ATENDIMENTO_GESTAO` ou `COLABORADOR`.

```text
GET    /api/cestas?busca=&modalidade=&tamanho=&subtipo=&status=
GET    /api/cestas/{id}
POST   /api/cestas
PUT    /api/cestas/{id}
PATCH  /api/cestas/{id}/inativar
PATCH  /api/cestas/{id}/reativar
```

O nome do modelo é gerado pelo backend a partir de sua classificação. Modelos
mensais exigem tamanho `P`, `M` ou `G` e geram `Cesta P`, `Cesta M` ou `Cesta G`.
Modelos emergenciais mantêm o tamanho nulo, exigem subtipo `PADRAO` ou
`DUAS_PESSOAS` e geram `Cesta Emergencial` ou `Cesta Emergencial 2 Pessoas`.
Somente um modelo ativo de cada classificação é permitido; históricos inativos da
mesma classificação são preservados. Modalidade, tamanho e subtipo não podem ser
alterados depois do cadastro.

O `POST` recebe classificação, descrição, observações e itens. O `PUT` recebe
somente descrição, observações e itens. Em cada item, `quantidadePorCesta`
representa quantas unidades completas da apresentação são usadas para compor uma
única cesta. A resposta `totalItensPorCesta` é a soma dessas unidades na composição
unitária; não representa cestas montadas ou disponíveis.

O cadastro do modelo não movimenta estoque. Montagem, saldo de cestas prontas e
entrega ainda não existem neste módulo. O campo legado de disponibilidade dos itens
não faz parte da API e ajustes de composição emergencial serão responsabilidade da
futura operação de montagem. Produtos do Brechó não são aceitos.

## Doações financeiras

Registra doações recebidas e suas entradas no caixa institucional. Administrador e
Atendimento/Gestão podem consultar, registrar e estornar. Consulte o
[contrato e os diagramas da Estória 19](docs/estoria-19-doacao-financeira.md).

## Atendimentos confidenciais

O novo módulo é independente do atendimento assistencial de Idosas. Administrador e
Atendimento/Gestão podem consultar e editar registros. O novo atendimento exige uma Pessoa Física ativa vinculada a uma família e aceita o minuto atual ou um horário futuro no fuso institucional.

```text
GET  /api/atendimentos-restritos?busca=&dataInicio=&dataFim=&page=0&size=12
GET  /api/atendimentos-restritos/pessoas?busca=&limit=20
GET  /api/atendimentos-restritos/{id}
POST /api/atendimentos-restritos
PUT  /api/atendimentos-restritos/{id}
GET  /api/atendimentos-restritos/{id}/versoes
GET  /api/atendimentos-restritos/{id}/auditoria
```

O `POST` exige `Idempotency-Key`. Relato e observações são cifrados com AES-256-GCM e
as respostas usam `no-store`. Antes de iniciar o backend, gere uma chave Base64 de 32
bytes e defina `CONFIDENTIAL_DATA_KEY_V1`. Um modelo sem valor real está em
`.env.example`; o arquivo `.env` local é ignorado pelo Git.

```powershell
$bytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$env:CONFIDENTIAL_DATA_KEY_V1 = [Convert]::ToBase64String($bytes)
docker compose up --build -d
```

Reutilizar a mesma chave com o mesmo conteúdo devolve o registro já criado. Alterar o
conteúdo com a chave já utilizada retorna `409`. Edições exigem `versao` e
`motivoAlteracao`, geram snapshot cifrado e retornam `409` quando outra pessoa já salvou
uma versão mais recente. A documentação detalhada e os diagramas estão em
`docs/estoria-15-atendimento-restrito.md`.

## Conferir o banco diretamente

Abra o cliente do MySQL dentro do contêiner:

```bash
docker exec -it mysql-sgcs mysql -uroot -proot123 sgcs_santa_rita
```

No console do MySQL, experimente:

```sql
SHOW TABLES;
SELECT id, nome, usuario, perfil FROM fisica;
exit;
```

## Executar os testes automatizados

```bash
./mvnw test
```

Os testes usam um banco H2 temporário em memória. Ele é criado no início dos testes e apagado no final, sem alterar os dados do MySQL.

## Parar ou reiniciar

Para parar os serviços e preservar os dados:

```bash
docker compose down
```

Para iniciar novamente:

```bash
docker compose up -d
```

Para apagar todo o banco de desenvolvimento e começar do zero:

```bash
docker compose down -v
docker compose up --build -d
```

O parâmetro `-v` remove o volume do MySQL e apaga definitivamente os dados locais.

## Testar com Postman

Importe o arquivo `postman/SGCS.postman_collection.json` no Postman. A collection usa
`http://localhost:8080` como `baseUrl`, realiza o login e armazena o JWT automaticamente.

Para executar o fluxo completo, abra o **Collection Runner** e mantenha a ordem das pastas:

1. Configuração inicial e autenticação
2. Pessoas físicas
3. Pessoas jurídicas
4. Consultas e autorização
5. Famílias
6. Atendimento da idosa
7. Inativação
8. Tipos de despesa
9. Agenda
10. Oficinas
11. Produtos de cestas básicas
12. Produtos do Brechó
13. Modelos de cesta básica
14. Despesas fixas
15. Atendimentos confidenciais

O primeiro setup aceita `201 Created` em banco vazio ou `409 Conflict` quando o administrador
`admin` já existe. Para repetir todos os casos positivos, o banco deve possuir esse administrador
com a senha `admin123`. A collection não apaga nem reinicia o banco automaticamente.
