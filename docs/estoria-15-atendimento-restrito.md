# Estória 15 — Atendimentos confidenciais

## Escopo

O módulo registra atendimentos confidenciais de Pessoas Físicas. Ele é independente da
ficha assistencial de Idoso (`Atendimento`) e não altera os endpoints existentes em
`/api/atendimentos`.

Somente os perfis `ADMINISTRADOR` e `ATENDIMENTO_GESTAO` podem consultar e editar os
registros. O catálogo de tipos é gerenciado exclusivamente por `ADMINISTRADOR`.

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
  TipoAtendimentoRestrito "1" <-- "0..*" AtendimentoRestrito
  AtendimentoRestrito "1" *-- "1..*" AtendimentoRestritoVersao
  AtendimentoRestrito "0..1" <-- "0..*" AuditoriaAtendimentoRestrito
  Fisica "1" <-- "0..*" AuditoriaAtendimentoRestrito : ator
```

```mermaid
erDiagram
  FISICA ||--o{ ATENDIMENTO_RESTRITO : recebe
  FISICA ||--o{ ATENDIMENTO_RESTRITO : cria
  TIPO_ATENDIMENTO_RESTRITO ||--o{ ATENDIMENTO_RESTRITO : classifica
  ATENDIMENTO_RESTRITO ||--|{ ATENDIMENTO_RESTRITO_VERSAO : possui
  ATENDIMENTO_RESTRITO o|--o{ AUDITORIA_ATENDIMENTO_RESTRITO : referencia
  FISICA ||--o{ AUDITORIA_ATENDIMENTO_RESTRITO : executa
```

A família é apenas contexto derivado do relacionamento atual de `Fisica`; não existe uma
FK redundante na tabela de atendimento restrito.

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
- Pessoa nova deve ser Física e ativa.
- Tipo inativo já vinculado pode ser mantido, mas não escolhido como novo vínculo.
- Data e horário futuros no fuso `America/Sao_Paulo` retornam `422`.
- Edição exige motivo e a versão lida pelo cliente; concorrência retorna `409`.
- Não existe exclusão, inativação, exportação ou anexos para o atendimento.
- Auditoria armazena somente operação, resultado, ator, horário, correlação e código
  genérico. Falhas sem autenticação permanecem somente no mecanismo de segurança.

## Contrato REST

```text
GET  /api/atendimentos-restritos?busca=&tipoId=&dataInicio=&dataFim=&page=0&size=12
GET  /api/atendimentos-restritos/pessoas?busca=&limit=20
GET  /api/atendimentos-restritos/{id}
POST /api/atendimentos-restritos                    (Idempotency-Key obrigatório)
PUT  /api/atendimentos-restritos/{id}
GET  /api/atendimentos-restritos/{id}/versoes
GET  /api/atendimentos-restritos/{id}/auditoria

GET   /api/tipos-atendimento-restrito?busca=&status=
GET   /api/tipos-atendimento-restrito/{id}
POST  /api/tipos-atendimento-restrito
PUT   /api/tipos-atendimento-restrito/{id}
PATCH /api/tipos-atendimento-restrito/{id}/inativar
PATCH /api/tipos-atendimento-restrito/{id}/reativar
```

A listagem é paginada (máximo 100 itens) e ordenada por data/hora e ID decrescentes.
O resumo não possui campos confidenciais.
