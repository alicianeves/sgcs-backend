# Estória 19 — Registrar Doação Financeira

Administrador e Atendimento/Gestão podem registrar valores recebidos, consultar doações e corrigir lançamentos por estorno. A doação pode ser de Pessoa Física ou Jurídica cadastrada, inclusive inativa, ou anônima. O recebimento pode ser retroativo. A data do recebimento e o instante de registro têm significados distintos.

## Modelo conceitual e ER

```mermaid
classDiagram
  Pessoa <|-- Fisica
  Pessoa <|-- Juridica
  Pessoa "0..1" <-- "0..*" DoacaoFinanceira : doador
  Fisica "1" <-- "0..*" DoacaoFinanceira : registrador
  Caixa "1" <-- "0..*" Movimento
  DoacaoFinanceira "1" <-- "1..2" Movimento : entrada e estorno
  Movimento "0..1" <-- "0..1" Movimento : entrada compensada
```

O vínculo opcional com Pessoa é permitido somente para a modalidade anônima. O caixa institucional é único. A doação confirmada tem uma entrada original. Uma doação estornada também tem um movimento corretivo, ligado à entrada original.

```mermaid
erDiagram
  PESSOA ||--o| FISICA : subtipo
  PESSOA ||--o| JURIDICA : subtipo
  PESSOA o|--o{ DOACAO_FINANCEIRA : doa
  FISICA ||--o{ DOACAO_FINANCEIRA : registra
  CAIXA ||--o{ MOVIMENTO : recebe
  DOACAO_FINANCEIRA ||--|{ MOVIMENTO : origina
  FISICA ||--o{ MOVIMENTO : registra
  MOVIMENTO o|--o| MOVIMENTO : compensa
```

A V17 cria `caixa`, `doacao_financeira` e `movimento`. A chave por doação e natureza impede duas entradas ou dois estornos. A FK composta garante que o valor do movimento corresponda ao valor da doação e vincula o estorno à mesma doação da entrada. Chaves estrangeiras preservam o histórico. O saldo é a soma de entradas menos os estornos, sem lançamento inicial.

## Regras e contrato REST

| Método e rota | Dados |
|---|---|
| `GET /api/doacoes-financeiras` | `busca`, `dataInicio`, `dataFim`, `tipoDoador`, `formaRecebimento`, `situacao`, `page`, `size`. Datas inclusivas e ordem decrescente por recebimento e ID. |
| `GET /api/doacoes-financeiras/doadores` | `tipo=FISICA\|JURIDICA`, `busca` opcional. Até 20 opções. |
| `GET /api/doacoes-financeiras/{id}` | Doação, autor, criação, observações, entrada original e estorno quando existente. |
| `POST /api/doacoes-financeiras` | Chave no cabeçalho `Idempotency-Key`. Criação retorna 201, repetição idêntica retorna 200, conteúdo diferente com mesma chave retorna 409. |
| `POST /api/doacoes-financeiras/{id}/estorno` | `{"justificativa":"Valor informado incorretamente"}`. Retorna o detalhe atualizado, ou 409 se já estornada. |

Exemplo de cadastro:

```json
{
  "tipoDoador": "ANONIMA",
  "doadorId": null,
  "valor": "100.00",
  "dataRecebimento": "2026-11-21",
  "formaRecebimento": "PIX",
  "descricaoForma": null,
  "observacoes": null
}
```

As quatro formas são PIX, dinheiro, transferência bancária e outra. Outra exige descrição de até 150 caracteres. Observações e justificativa têm limite de 1.000 caracteres. O backend valida o valor decimal positivo e compara a data de recebimento com o dia atual no fuso institucional. As rotas exigem JWT de um perfil autorizado. Requisições inválidas retornam 400, recursos inexistentes 404 e operação concorrente repetida 409.

Cadastro e entrada confirmam na mesma transação. O estorno usa uma transação que bloqueia a doação, preserva o original e registra autor, horário e motivo da compensação. Para corrigir R$ 1.000,00 informados em vez de R$ 100,00, estorne os R$ 1.000,00 e registre uma nova doação de R$ 100,00. O estorno corrige o caixa e não efetua devolução ao doador.

## Protótipos de navegação

```text
Financeiro > Doações financeiras                 [Nova doação]
Busca | Recebimento inicial e final | Tipo | Forma | Situação
Doador | Valor | Recebimento | Forma | Situação | [Visualizar doação]

Nova doação
Tipo de doador | Doador pesquisável quando identificado
Valor recebido | Data do recebimento | Forma | Descrição se Outra
Observações                                      [Cancelar] [Registrar doação]

Doação de …
Doador | Valor original | Recebimento | Forma | Situação
Responsável pelo cadastro | Horário de criação | Observações
Entrada no caixa | Estorno e justificativa, quando houver
                                                 [Estornar doação]

Estornar doação?
Identificação e valor original | Aviso de preservação do lançamento
Justificativa obrigatória                        [Cancelar] [Confirmar estorno]
```

## Consulta do Caixa

**Financeiro > Caixa** apresenta o saldo registrado, as entradas, as saídas e os estornos.
Os indicadores consideram todo o histórico registrado. O filtro por datas afeta
somente o extrato. Saldo registrado zero indica ausência de efeito líquido nos
movimentos do SGCS e não estabelece quanto dinheiro a instituição possuía antes
da implantação. Se a instituição aprovar um saldo inicial, ele deve ser
registrado uma única vez, como movimento de implantação com valor, data efetiva,
responsável e referência à aprovação.

`GET /api/caixa` é uma consulta para Administrador e Atendimento/Gestão. Aceita
`dataInicio` e `dataFim` inclusivas sobre a data efetiva, além de `page` e
`size` (20 por padrão, até 100). O extrato ordena por data efetiva e ID
decrescentes e mostra origem, registro de origem, valor, autor, data de registro
e referência ao movimento original quando for estorno.

O serviço de movimentações grava entradas e estornos dentro da mesma transação
da doação. A V17 continua garantindo referências e valores entre doação e
movimento. O cálculo usa a categoria e o efeito no saldo definidos por natureza.
As futuras origens deverão acrescentar seus próprios vínculos e regras nesse
mesmo razão, quando suas respectivas estórias forem implementadas. Nesta etapa,
somente doações e seus estornos geram movimentos.
