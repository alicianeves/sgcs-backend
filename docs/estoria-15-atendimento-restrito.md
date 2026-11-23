# Estória 15 — Atendimentos confidenciais

## Escopo

O módulo registra atendimentos confidenciais de Pessoas Físicas. Ele é independente da
ficha assistencial de Idoso (`Atendimento`) e não altera os endpoints existentes em
`/api/atendimentos`.

Somente os perfis `ADMINISTRADOR` e `ATENDIMENTO_GESTAO` podem consultar e editar os
registros.

## Modelo implementado

```mermaid
classDiagram
  class Fisica
  class TipoAtendimentoRestrito {
    +Long id
    +String nome
    +boolean status
  }
  class AtendimentoRestrito {
    +Long id
    +LocalDateTime dataHoraAtendimento
    +String relatoCriptografado
    +String observacoesCriptografadas
    +Long versao
  }
  class AtendimentoRestritoVersao {
    +Long numeroVersao
    +String motivoAlteracao
    +String snapshotCriptografado
  }
  class AuditoriaAtendimentoRestrito {
    +Operacao operacao
    +Resultado resultado
    +LocalDateTime dataHora
    +String correlacao
  }

  Fisica "1" <-- "0..*" AtendimentoRestrito : pessoa atendida
  Fisica "1" <-- "0..*" AtendimentoRestrito : autor original
  TipoAtendimentoRestrito "0..1" <-- "0..*" AtendimentoRestrito : referência legada
  Familia "0..1" <-- "0..*" Fisica : vínculo atual
  AtendimentoRestrito "1" *-- "1..*" AtendimentoRestritoVersao
  AtendimentoRestrito "0..1" <-- "0..*" AuditoriaAtendimentoRestrito
  Fisica "1" <-- "0..*" AuditoriaAtendimentoRestrito : ator
```

```mermaid
erDiagram
  FISICA ||--o{ ATENDIMENTO_RESTRITO : recebe
  FISICA ||--o{ ATENDIMENTO_RESTRITO : cria
  FAMILIA o|--o{ FISICA : compoe
  TIPO_ATENDIMENTO_RESTRITO o|--o{ ATENDIMENTO_RESTRITO : legado
  TIPO_ATENDIMENTO_RESTRITO o|--o{ ATENDIMENTO_RESTRITO_VERSAO : legado
  ATENDIMENTO_RESTRITO ||--|{ ATENDIMENTO_RESTRITO_VERSAO : possui
  ATENDIMENTO_RESTRITO o|--o{ AUDITORIA_ATENDIMENTO_RESTRITO : referencia
  FISICA ||--o{ AUDITORIA_ATENDIMENTO_RESTRITO : executa
```

A família exibida é derivada de `Fisica.familia`. Uma alteração desse vínculo pode mudar a família exibida em registros antigos. A V16 torna opcionais as duas referências ao catálogo e preserva o catálogo, as chaves estrangeiras e todos os dados legados.

## Proteção do conteúdo

- Relato e observações são cifrados com AES-256-GCM antes da persistência.
- Cada campo usa IV aleatório e AAD que inclui contexto, nome do campo e versão.
- O envelope persistido possui versão (`v1`) para permitir rotação/migração futura.
- A chave externa `CONFIDENTIAL_DATA_KEY_V1` deve conter exatamente 32 bytes em Base64.
- A chave não é gravada no repositório, no banco, em logs ou nas respostas.
- Resumos e auditoria nunca contêm relato ou observações.
- Respostas de `/api/atendimentos-restritos` usam `Cache-Control: no-store`.

Exemplo para gerar a chave no PowerShell:

```powershell
$bytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
[Convert]::ToBase64String($bytes)
```

Guarde o resultado em uma variável de ambiente ou em `.env` local (ignorado pelo Git).
Perder a chave impede a leitura dos dados cifrados; sua cópia segura e rotação são
responsabilidades operacionais obrigatórias.

## Fluxos e regras

```mermaid
sequenceDiagram
  actor U as Usuário autorizado
  participant API
  participant DB
  U->>API: POST + Idempotency-Key
  API->>DB: bloqueia autor e verifica chave
  alt mesma chave e mesmo conteúdo
    API-->>U: 200 + registro existente
  else chave reutilizada com outro conteúdo
    API-->>U: 409
  else novo registro
    API->>API: cifra relato e observações
    API->>DB: atendimento + versão inicial
    API-->>U: 201
  end
```

- Pessoa e autor original são imutáveis.
- O cadastro exige Pessoa Física ativa e vinculada a uma família. A avaliação da família e o perfil da pessoa atendida não afetam a elegibilidade. Se o cliente informar `familiaId`, o backend confirma a correspondência com o vínculo atual.
- O formulário e a API de atendimento dispensam tipos. As rotas do catálogo foram desativadas.
- Novo atendimento ou remarcação aceita o minuto atual e horários futuros no relógio institucional (`America/Sao_Paulo` por padrão). Uma data ou minuto passado retorna `422`. Correções de conteúdo podem manter um horário histórico.
- Edição exige motivo e a versão lida pelo cliente; concorrência retorna `409`.
- Não existe exclusão, inativação, exportação ou anexos para o atendimento.
- Auditoria armazena somente operação, resultado, ator, horário, correlação e código
  genérico. Falhas sem autenticação permanecem somente no mecanismo de segurança.

## Contrato REST

```text
GET  /api/atendimentos-restritos?busca=&dataInicio=&dataFim=&page=0&size=12
GET  /api/atendimentos-restritos/pessoas?busca=&limit=20
GET  /api/atendimentos-restritos/{id}
POST /api/atendimentos-restritos                    (Idempotency-Key obrigatório)
PUT  /api/atendimentos-restritos/{id}
GET  /api/atendimentos-restritos/{id}/versoes
GET  /api/atendimentos-restritos/{id}/auditoria
```

A listagem é paginada (máximo 100 itens) e ordenada por data/hora e ID decrescentes.
O resumo não possui campos confidenciais.

## Fluxo da interface

**Novo atendimento** → **Pessoa Física** (busca por nome ou CPF, com família) → **Data do atendimento** e **Horário** → **Relato** e **Observações** → **Registrar atendimento**. A consulta permanece disponível no card, com abas de versões e auditoria.

O formulário usa o calendário do SGCS. Para o dia atual, o campo de horário usa o
minuto corrente como limite. Na edição, a data e o horário antigos continuam
visíveis e são preservados quando somente o conteúdo for corrigido.

```text
Novo atendimento
  Pessoa Física *  [Pesquisar por nome ou CPF]
  Família          [Exibida conforme a pessoa selecionada]
  Data *           [dd/mm/aaaa]       Horário * [hh:mm]
  Relato *         [                                 ]
  Observações      [                                 ]
                           [Cancelar] [Registrar atendimento]
```
