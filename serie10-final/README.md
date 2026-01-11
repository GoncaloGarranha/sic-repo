# SIC - Saga Pattern Replication System

Sistema distribuído implementando o padrão SAGA com replicação de dados entre múltiplos serviços.

## Arquitetura

O sistema é composto por:
- **HQ Service** (Headquarters): Serviço central com base de dados master
- **Online Store**: Serviço de vendas online com:
  - **Sales Service**: Orquestração de SAGA para processamento de vendas
  - **Stock Service**: Gestão de inventário
  - **Payment Service**: Processamento de pagamentos
- **Replicação**: Sincronização de dados entre store-db e hq-db via logical replication

## Pré-requisitos

- Java 1.80_472 amazon coretto 
- Maven
- Docker & Docker Compose

## Inicialização do Sistema

### 1. Compilar o Projeto

```bash
mvn clean package -DskipTests
```

Este comando compila todos os módulos Maven (HQ Service, Sales Service, Stock Service, Payment Service) e gera os JAR executáveis.

### 2. Iniciar Containers Docker

```bash
docker-compose up
```

Este comando inicia todos os containers definidos nos ficheiros `docker-compose.yml`:
- Containers de base de dados (PostgreSQL para cada serviço)
- Containers dos serviços (HQ, Sales, Stock, Payment)

**Nota**: Assegurar-se que Docker Desktop está em execução antes de executar este comando.

### 3. Limpar Replicação (Opcional - apenas se reinicar)

```powershell
.\cleanup-replication.ps1
```

Este script PowerShell remove as configurações de replicação existentes:
- Remove publicações e subscrições nas bases de dados
- Limpa slots de replicação lógica
- Prepara o ambiente para uma nova inicialização

**Use este comando quando**:
- Precisa resetar completamente o sistema
- Houve falhas na replicação anteriormente
- Quer começar do zero

### 4. Inicializar Replicação

```powershell
.\init-replication.ps1
```

Este script PowerShell configura a replicação lógica do PostgreSQL:
- Cria publicações na base de dados master (hq-db)
- Cria subscrições nas bases de dados subscriber (store-db)
- Configura slots de replicação
- Valida a sincronização inicial


## Fluxo de Inicialização Completo

Para uma inicialização limpa do zero:

```powershell
# 1. Compilar
mvn clean package -DskipTests

# 2. Iniciar containers
docker-compose up

# 3. Limpar replicação anterior (em outro terminal)
.\cleanup-replication.ps1

# 4. Configurar nova replicação
.\init-replication.ps1
```

## Verificação de Status

### Verificar Containers

```bash
docker ps
```

Todos os serviços devem estar em estado `Up`.

### Verificar Replicação

O script `init-replication.ps1` no final executa validações automáticas:
- Conta de registos em tabelas da base de dados master
- Verifica se os dados foram replicados para o subscriber
- Exibe diferenças, se existirem

## Resolução de Problemas

### Docker não inicia
- Verificar se Docker Desktop está em execução
- Verificar espaço em disco disponível
- Limpar imagens/containers antigos: `docker system prune`

### Replicação falha
```powershell
# Limpar e reiniciar
.\cleanup-replication.ps1
Start-Sleep -Seconds 5
.\init-replication.ps1
```

### Porta já em uso
Identificar e matar o processo:
```bash
netstat -ano | findstr "porta"
taskkill /PID <pid> /F
```

### Base de dados inválida
Os scripts de migração (Flyway) são executados automaticamente ao iniciar os containers. Se algo falhar:
```bash
# Remover containers e volumes
docker-compose down -v

# Recompilar e reiniciar
mvn clean package -DskipTests
docker-compose up
```

## Estrutura de Ficheiros

```
serie10-final/
├── pom.xml                          # POM principal (multi-módulo)
├── README.md                        # Este ficheiro
├── docker-compose.yml               # Orquestração de containers root
├── cleanup-replication.ps1          # Script de limpeza de replicação
├── init-replication.ps1             # Script de inicialização de replicação
│
├── hq-service/                      # Serviço de Headquarters
│   ├── pom.xml
│   ├── Dockerfile
│   ├── docker-compose.yml
│   └── setup-master/               # Scripts SQL de inicialização
│
└── online-store/                    # Serviço de loja online
    ├── pom.xml
    ├── docker-compose.yml
    │
    ├── sales-service/              # Serviço de vendas
    │   ├── pom.xml
    │   ├── Dockerfile
    │   └── setup-master/           # Scripts SQL (SAGA, schema)
    │
    ├── stock-service/              # Serviço de stock
    │   ├── pom.xml
    │   ├── Dockerfile
    │   └── setup-master/
    │
    └── payment-service/            # Serviço de pagamentos
        ├── pom.xml
        ├── Dockerfile
        └── setup-master/
```

## Variáveis de Ambiente

Os containers lêem configurações de variáveis de ambiente definidas no `docker-compose.yml`:
- Credenciais de base de dados
- URLs dos serviços
- Configurações de replicação

Para modificar, editar os ficheiros `docker-compose.yml` antes de executar `docker-compose up`.

## Logs

Ver logs de um serviço:

```bash
# Último 50 linhas
docker logs -n 50 <container-name>

# Seguir em tempo real
docker logs -f <container-name>

# Filtrar por palavra-chave
docker logs <container-name> | findstr "ERROR"
```

## Ciclo de Desenvolvimento

1. **Modificar código** em qualquer módulo
2. **Compilar**: `mvn clean package -DskipTests`
3. **Reconstruir imagem**: `docker-compose build <service>`
4. **Reiniciar container**: `docker-compose up -d <service>`
5. **Verificar logs**: `docker logs -f <container-name>`

## Contacto & Suporte

Para dúvidas sobre implementação ou problemas, consultar documentação técnica em `docs/`.

---

**Data**: Janeiro 2026  
**Versão**: 1.0.0
