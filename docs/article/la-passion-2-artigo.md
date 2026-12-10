# La Passion 2.0: Serviço Inteligente e Multi-Tenant de Recomendação Comportamental e Contextual

Autores: William Yuri Ribeiro Silva, Matheus Gomes Dourado e Sérgio Rodrigues da Silva Junior (Projeto de Extensão — Evolução do projeto *La Passion: Big Data*)

---

## Resumo

O projeto La Passion 2.0 propõe a reengenharia e evolução de um serviço independente de recomendação inteligente (*Recommendation-as-a-Service* — RaaS) voltado à personalização de aplicativos com base no perfil comportamental histórico dos usuários e no contexto temporal e espacial de uso. O objetivo central é ampliar o engajamento de usuários finais em aplicações de múltiplos segmentos — como mobilidade urbana, entregas, varejo e saúde — por meio de sugestões dinâmicas que se adaptam ao horário do dia, dia da semana, recorrência e localização. Concebido como um projeto de extensão extensível e financeiramente sustentável, o sistema substitui o protótipo inicial (baseado em Flask e AlloyDB) por uma arquitetura hexagonal componentizada em monorepo utilizando Java (LTS) com Quarkus e *Virtual Threads*, banco relacional e geoespacial PostgreSQL com PostGIS, migrações Flyway, isolamento nativo multi-tenant (@TenantId) e algoritmos de *clustering* não supervisionado via biblioteca SMILE encapsulados por uma interface plugável (ScoringEngine). No ecossistema cliente, adota-se uma base única em Flutter (Dart) capaz de compilar simultaneamente para um Progressive Web App (PWA via WebAssembly) — equipado com laboratório interativo de simulação temporal (*Time-Travel*) e inspeção de *clusters* — e para aplicativos móveis nativos multiplataforma (Android e iOS). A arquitetura proposta elimina gargalos de custo em nuvem identificados na primeira versão, formaliza contratos rigorosos de integração via OpenAPI 3.1 e estabelece um protocolo de avaliação cronológica contínua baseado em *Hit Rate@K* e *Mean Reciprocal Rank* (MRR).

Palavras-chave: Recomendação Contextual. Perfil do Usuário. Multi-Tenancy. Clustering Espaço-Temporal. Quarkus. Flutter.

---

## Abstract

The La Passion 2.0 project proposes the re-engineering and evolution of an independent intelligent recommendation service (*Recommendation-as-a-Service* — RaaS) focused on personalizing client applications based on users' historical behavioral profiles and spatio-temporal usage context. Its primary goal is to increase end-user engagement across diverse application verticals — such as urban mobility, delivery, retail, and healthcare — by delivering real-time contextual suggestions tailored to time of day, day of week, recurrence, and location. Designed as an extensible and cost-sustainable university extension project, the platform replaces the legacy prototype (built with Flask and AlloyDB) with a componentized hexagonal monorepo architecture powered by Java (LTS) and Quarkus (*Virtual Threads*), PostgreSQL with PostGIS, Flyway schema migrations, native multi-tenant isolation (@TenantId), and unsupervised clustering via SMILE behind a pluggable ScoringEngine port. On the client side, a unified Flutter (Dart) codebase compiles both into an interactive WebAssembly Progressive Web App (PWA) — featuring a live *Time-Travel* context simulator and cluster inspector — and into native cross-platform mobile apps (Android and iOS). This architecture resolves the cloud cost bottlenecks observed in version 1.0, enforces strict OpenAPI 3.1 integration contracts, and establishes a reproducible chronological evaluation pipeline tracking *Hit Rate@K* and *Mean Reciprocal Rank* (MRR).

Keywords: Contextual Recommendation. User Profile. Multi-Tenancy. Spatio-Temporal Clustering. Quarkus. Flutter.

---

## 1. Introdução

Com o avanço da personalização em serviços digitais, sistemas de recomendação tornaram-se essenciais para reduzir o atrito cognitivo e aprimorar a experiência do usuário final. No contexto de aplicativos de mobilidade urbana, entregas ou rotinas de saúde, a probabilidade de aceitação de uma sugestão cresce substancialmente quando o sistema considera não apenas preferências estáticas, mas o contexto exato da requisição — como horário local, dia da semana, sazonalidade semanal e ponto de origem.

O projeto La Passion foi originalmente concebido com o objetivo de fornecer essa camada de inteligência como um serviço independente, permitindo que desenvolvedores e organizações integrem recomendações contextuais em seus aplicativos sem precisar construir infraestruturas próprias de ciência de dados. Na sua primeira iteração experimental (*La Passion 1.0*), validou-se a viabilidade conceitual da proposta utilizando uma API em Python (Flask e Gunicorn), persistência em AlloyDB na Google Cloud Platform (GCP) e um protótipo de interface Android inspirado no Uber. Contudo, o desenvolvimento inicial revelou limitações arquiteturais e operacionais importantes: o alto custo de manutenção do banco gerenciado em nuvem após o término do período gratuito, a ausência de isolamento multi-tenant para múltiplos aplicativos clientes, limitações na modelagem numérica de coordenadas geográficas e o acoplamento que dificultou a consolidação do motor de *clustering* junto ao repositório principal.

Diante dessas lições, o La Passion 2.0 reestrutura integralmente a plataforma como um projeto de extensão universitária robusto, aberto à evolução contínua e orientado por contratos (*Contract-First Engineering*). A nova arquitetura adota Java LTS com Quarkus no backend para garantir tipagem forte, suporte nativo a múltiplos *tenants* (empresas e aplicativos integradores) e baixo consumo de memória em contêineres Docker, aliado ao PostgreSQL com PostGIS para processamento geoespacial sem aprisionamento tecnológico (*vendor lock-in*). Na camada de apresentação e validação prática, um cliente unificado em Flutter (Dart) viabiliza tanto aplicativos móveis nativos (Android e iOS) quanto um PWA em WebAssembly, permitindo demonstrações instantâneas com simulação interativa de horários e perfis comportamentais.

---

## 2. Desenvolvimento

### 2.1 Metodologia

A metodologia adotada no desenvolvimento do La Passion 2.0 fundamenta-se na Arquitetura Hexagonal Componentizada (*Ports and Adapters*) organizada em um monorepo governado por uma base de conhecimento estruturada (.kb/), Registros de Decisão Arquitetural (ADRs) e contratos formais versionados. Essa abordagem garante que o domínio matemático, o motor de agrupamento, a camada de persistência e os aplicativos clientes evoluam em etapas incrementais e commits atômicos sem bloqueios mútuos.

No backend, o serviço RESTful (/v1) é estruturado em múltiplos módulos desacoplados sobre Java LTS e Quarkus 3.x LTS, utilizando *Virtual Threads* (Project Loom) para alta concorrência com baixo consumo de recursos. O gerenciamento de dados relacionais e espaciais utiliza PostgreSQL estendido pelo PostGIS, armazenando coordenadas geográficas reais no padrão WGS84 (GEOGRAPHY(Point, 4326)) e controlando a evolução do esquema via Flyway. Para atender múltiplos aplicativos clientes na mesma infraestrutura com segurança e privacidade, aplica-se isolamento multi-tenant por discriminador (@TenantId via Hibernate ORM Panache) autenticado por chaves de API com *hash* criptográfico.

Para o ecossistema cliente e demonstração em banca e atividades de extensão, desenvolve-se uma aplicação unificada em Flutter (Dart) — isenta de dependências em React ou JavaScript manual — compilada para dois alvos complementares: (1) um PWA WebAssembly (skwasm) acessível instantaneamente por navegador ou QR Code, contendo tanto a interface de mobilidade estilo Uber quanto um painel de simulação temporal (*Time-Travel Lab*) e alternância entre verticais (mobilidade, delivery e saúde); e (2) aplicativos móveis nativos para Android e iOS, integrados a sensores reais de GPS e fila local tolerante a falhas de rede. Toda a comunicação entre cliente e servidor ocorre exclusivamente através do contrato OpenAPI 3.1 em JSON.

### 2.1.2 Clustering e Modelagem Espaço-Temporal

Assim como na concepção original do projeto, a técnica de clustering constitui o núcleo analítico do La Passion 2.0 para descobrir padrões de hábito em registros não rotulados. Conforme destacado por Oyewole e Thopil (2023), o agrupamento não supervisionado permite extrair estruturas latentes de similaridade sem exigir categorização manual prévia, mas impõe desafios críticos quanto à escolha do número de grupos, tratamento de ruído, seleção de atributos e validação contínua conforme o volume de eventos cresce.

Para superar esses desafios de forma matematicamente consistente no La Passion 2.0, a engenharia de atributos e o motor de recomendação (encapsulados pela interface pura ScoringEngine) aplicam quatro mecanismos complementares:

1. Codificação Cíclica do Tempo Local: Em vez de tratar horas linearmente (onde 23:55 e 00:05 pareceriam distantes), os carimbos de tempo UTC são convertidos para o fuso horário local do usuário (ex.: America/Manaus) e projetados no espaço vetorial 5D (sen(2π · t / 1440), cos(2π · t / 1440), 0,30 · sen(dow), 0,30 · cos(dow), ±fim\_de\_semana), preservando separação nítida entre dias úteis e fins de semana.
1. Agrupamento Geodésico com Tratamento de Ruído (SMILE): Para verticais espaciais como mobilidade, utiliza-se distância geodésica de Haversine combinada ao algoritmo baseado em densidade DBSCAN (SpatialPlaceClusterer via biblioteca JVM SMILE), permitindo coalescer variações naturais de GPS (raio padrão de 150 m) em torno de um mesmo destino físico e descartar visitas esporádicas como ruído (Clustering.OUTLIER), além de correlacionar a origem histórica de partida (*Origin-Destination route affinity*) com atenuação para locais a menos de 120 m do ponto atual.
1. Decaimento Temporal Exponencial: Eventos históricos recebem pesos proporcionais a exp(-λ · Δt) (meia-vida padrão de 14 dias), permitindo que o perfil acompanhe mudanças rápidas na rotina do usuário (como troca de local de trabalho ou semestre letivo).
1. Escada de Cold-Start e Extensibilidade Resiliente: Usuários novos sem histórico individual degradam suavemente via ColdStartLadder do motor personalizado (personalized\_cluster) para tendências contextuais de coorte (hybrid\_cohort) e popularidade contextual do *tenant* (fallback\_popular), protegidos em produção pelo decorador ResilientScoringEngine. Além disso, o desacoplamento via ScoringEngine permite acoplar futuramente modelos avançados via ONNX Runtime sem alterar a API pública.

### 2.2 Visão Geral do Sistema e Fluxo de Serviços

O sistema La Passion 2.0 é dividido em quatro camadas desacopladas por portas e contratos formais, conforme ilustrado na **Figura 1**:

* Camada Cliente Unificada (Flutter Mobile & WebAssembly PWA): Construída em código único Dart (material\_ui) e compilada tanto para WebAssembly (main.dart.wasm + fallback JS) quanto para dispositivos móveis nativos (Android e iOS), isenta de JavaScript ou dart:html. Implementa os módulos core\_design (temas Dark/Light e catálogo bilíngue PT-BR/EN-US), core\_contracts (RecommendationGateway com HttpRecommendationGateway, MockRecommendationGateway e decorador offline OutboxRecommendationGateway, além da porta LocationContextPort com GeolocatorLocationAdapter), feature\_mobility (mapa interativo OpenStreetMap via flutter\_map, aceitação em 1 toque e descarte com *cooldown*), feature\_simulator (*Time-Travel Lab*, controle de fila offline, painel de métricas online e Inspetor de Clusters SMILE) e feature\_verticals (alternância ao vivo entre Mobilidade, Delivery e Saúde).
* Firewall de Contrato e Borda REST (lp-api / OpenAPI 3.1): Valida payloads de entrada, autentica a chave do aplicativo cliente (X-API-Key), injeta o contexto isolado do *tenant*, gerencia caches limitados em memória (Caffeine) e padroniza respostas de erro no formato RFC 9457.
* Núcleo de Domínio e Motor de Inteligência (lp-domain, lp-engine-baseline, lp-engine-smile, lp-simulator): Módulos Java puros responsáveis pela extração de atributos espaço-temporais, execução in-process dos algoritmos de *clustering* via SMILE, decorador FeedbackAdjuster em ciclo fechado, escada de *cold-start* e avaliação offline cronológica.
* Persistência Multi-Tenant e Geoespacial (lp-persistence / PostgreSQL + PostGIS): Armazena perfis de *tenants*, usuários pseudonimizados, catálogo multi-vertical, eventos comportamentais idempotentes, perfis de *clusters* e métricas de *feedback* indexadas temporalmente.

**Figura 1 — Arquitetura hexagonal componentizada em monorepo do La Passion 2.0 (ADR-002 e ADR-003)**

*Fonte: Elaborado pelos autores (2026), diagrama fonte `01-componentized-architecture.pt-br.drawio.svg`.*

O fluxo operacional do serviço no backend divide-se em três ciclos integrados (conforme detalhado na **Figura 2**): (1) Ingestão (POST /v1/events e fila offline), que grava interações de forma atômica e idempotente (RETURNING \*) e invalida caches de perfil; (2) Consulta Contextual (POST /v1/recommendations/query), que combina cache Caffeine (< 25 ms em aquecimento), escore espaço-temporal e ajustes do FeedbackAdjuster retornando confiança e códigos de explicabilidade (reason\_codes); e (3) Feedback e Telemetria Online (POST /v1/feedback, GET /v1/metrics/summary e /q/metrics), que contabiliza impressões, aceitações (@1/@K), rejeições e latências p50/p95 por *tenant*.

**Figura 2 — Fluxo multi-tenant de ingestão, clustering SMILE, cache Caffeine e scoring online**

*Fonte: Elaborado pelos autores (2026), diagrama fonte `03-backend-service-and-clustering-flow.pt-br.drawio.svg`.*

### 2.3 Tecnologias Utilizadas

| Tecnologia | Função na Arquitetura La Passion 2.0 | | --- | --- | | Java (21/25 LTS) & Quarkus 3.x LTS | Backend cloud-native com Virtual Threads, injeção de dependência em tempo de build e API RESTful /v1 | | SMILE (smile-core) | Motor JVM in-process para algoritmos de clustering não supervisionado (DBSCAN, HDBSCAN, K-Means) | | PostgreSQL 16/17 & PostGIS | Persistência relacional e indexação geoespacial (GEOGRAPHY WGS84) de baixo custo operacional | | Hibernate Panache (@TenantId) & Flyway | Isolamento multi-tenant automático por aplicativo cliente e versionamento determinístico de banco de dados | | SmallRye OpenAPI 3.1 | Documentação viva e contrato formal de comunicação entre backend, PWA, mobile e sistemas externos | | Flutter (Dart — Mobile & WebAssembly) | Base única compilada para app nativo multiplataforma (Android/iOS) e PWA interativo de demonstração | | Docker, Docker Compose & Nginx | Containerização enxuta dos serviços e hospedagem do PWA Wasm com cabeçalhos de isolamento (COOP/COEP) |

### 2.4 Cases de Sucesso e Fundamentação Teórica

#### 2.4.1 Tratamento de Dados, Multi-Tenancy e Privacidade

Um dos referenciais fundamentais desde a concepção do projeto La Passion é o estudo *Implementation of cloud computing in the German healthcare system*, de Putzier et al. (2024), que analisa a coleta e o processamento seguro de dados compartilhados em ecossistemas digitais sensíveis para suporte inteligente à decisão. No La Passion 2.0, essa inspiração traduz-se diretamente em requisitos concretos de engenharia de privacidade (*Privacy by Design*) e conformidade com a LGPD já operacionalizados na camada de persistência: isolamento estrito em nível de ORM entre organizações clientes via discriminador UUID (@TenantId com UuidTenantIdentifierResolver), identificação de usuários finais exclusivamente por chaves pseudônimas (external\_user\_id) sem exigência de dados pessoais sensíveis, resolução segura de credenciais X-API-Key / Bearer via hash SHA-256 em consulta JDBC isolada antes da abertura de sessão Hibernate e exclusão integral atômica em cascata do histórico do usuário (DELETE /v1/users/{external\_user\_id}).

#### 2.4.2 UX Design e Agência em Sistemas de Recomendação

Outro pilar conceitual mantido e aprofundado é o trabalho *AI as a Design Material: Dealing with New Agencies*, de Sangüesa e Guersenzvaig (2019), no qual sistemas algorítmicos são compreendidos como um "material de design" dotado de agência capaz de influenciar ativamente o fluxo de decisão do usuário. No La Passion 2.0, essa perspectiva materializa-se diretamente na interface Flutter e no *Time-Travel Lab* implementados na Milestone M3 (representados na **Figura 3**): em vez de impor recomendações opacas, cada sugestão exibe barras calibradas de escore, selos cromáticos de confiança (ALTA / MÉDIA / BAIXA), etiquetas explicáveis traduzidas em linguagem natural (ex.: *Rotina matinal (dia útil)*, *Virada de turno noturno*, *Próximo à origem*), halos geográficos no mapa OpenStreetMap e registro em 1 toque com feedback imediato — preservando a autonomia, a auditabilidade e a legibilidade tanto no uso móvel quanto em projeções acadêmicas.

**Figura 3 — Fluxo de experiência do usuário final, Laboratório Time-Travel e feedback em ciclo fechado**

*Fonte: Elaborado pelos autores (2026), diagrama fonte `02-end-user-and-demo-flow.pt-br.drawio.svg`.*

### 2.5 Indústria 4.0 e Extensibilidade Multi-Vertical

A Indústria 4.0 caracteriza-se pela convergência entre sistemas interconectados, ciência de dados em tempo real, computação em nuvem eficiente e automação inteligente orientada ao contexto. O La Passion 2.0 alinha-se diretamente a esses princípios ao democratizar a tomada de decisão personalizada como um componente modular reutilizável.

Graças à modelagem genérica de itens de catálogo (CatalogItem com suporte opcional a coordenadas espaciais e metadados estruturados em JSONB) e ao isolamento de componentes, a mesma instância do serviço atende desde o aplicativo vitrine de mobilidade urbana até cenários de recomendação de refeições por faixa horária, sugestão de produtos recorrentes no varejo ou lembretes adaptativos de hábitos de saúde — bastando provisionar um novo *tenant* sem qualquer alteração estrutural no código-fonte central.

---

## 3. Evolução Arquitetural: La Passion 1.0 para 2.0

A Tabela a seguir sintetiza os avanços estruturais estabelecidos na transição da prova de conceito original para a arquitetura da versão 2.0:

| Dimensão Técnica | Protótipo La Passion 1.0 (2025) | Plataforma La Passion 2.0 (Atual) | | --- | --- | --- | | Escopo e Isolamento | Esquema único global focado apenas em registros (lat, lon, class) | Núcleo RaaS multi-vertical com isolamento multi-tenant nativo (@TenantId) | | Precisão Geoespacial e Temporal | Coordenadas inteiras (int) e carimbo temporal sem fuso do usuário | Coordenadas reais WGS84 (float64 / PostGIS) e tempo cíclico (sen/cos) no fuso local | | Motor de Recomendação | Experimentos externos não integrados ao repositório (\~63% mock) | Motor JVM modular (lp-engine-baseline + lp-engine-smile) validado por testes de contrato | | Sustentabilidade em Nuvem | GCP AlloyDB (custo inviável após término do crédito gratuito) | PostgreSQL + PostGIS padrão em contêineres enxutos (< 350 MB RAM total estimada) | | Aplicação Cliente e Demonstração | Interface estática em Java/Android sem conexão HTTP finalizada | Código único Flutter compilado para PWA WebAssembly (Time-Travel Lab) e Android/iOS nativo |

---

## 4. Resultados Parciais e Protocolo Experimental

Na primeira versão do projeto, testes exploratórios com dados simulados demonstraram aproximadamente 63% de precisão na correspondência entre perfis horários e sugestões, confirmando a hipótese do produto, porém esbarrando na ausência de um *pipeline* reprodutível de validação e nos custos de hospedagem na nuvem.

Na Milestone M0 concluída (v0.0.1 — Fundação do Monorepo, Portas Hexagonal Puras e Firewall OpenAPI), foram consolidados os alicerces estruturais do projeto:

1. Auditoria Técnica Completa e Governança de Engenharia: Mapeamento integral das lacunas da v1.0 e estabelecimento da base de conhecimento (.kb/), decisões arquiteturais (ADR-001 a ADR-003) e *Git hooks* automatizados que garantem commits atômicos, integridade de diagramas .drawio.svg e pureza hexagonal entre módulos.
1. Backend Multi-Módulo e Motor Baseline Verificado por Contrato: Estruturação do *reactor* Maven (./mvnw) com 7 módulos isolados em Java (lp-domain, lp-engine-api, lp-engine-baseline, lp-engine-smile, lp-persistence, lp-api, lp-simulator), validação geodésica WGS84 (GeoPoint) e resolução de fuso horário local em Java puro, e aprovação da suíte compartilhada ScoringEngineContractTest.
1. Serviço Quarkus, Firewall OpenAPI 3.1 e Cliente Flutter Desacoplado: Inicialização do serviço REST lp-api em Quarkus 3.40.2, publicação de openapi-v1.yaml, composição PostGIS e estruturação do cliente Flutter (apps/client).
1. Protocolo de Avaliação Quantitativa Reprodutível (lp-simulator): Especificação do protocolo cronológico com métricas HR@K, MRR, NDCG@5 e meta de latência p95 < 100 ms.

Na Milestone M1 concluída (v0.1.0 — Núcleo Multi-Tenant PostGIS, Segurança e Ingestão Idempotente), o sistema passou a persistir e isolar dados reais em banco geoespacial:

1. Esquema Versionado, Auth SHA-256 e Ingestão Idempotente: Migração Flyway V1 em PostgreSQL + PostGIS 3.4, isolamento @TenantId via UuidTenantIdentifierResolver, autenticação TenantAuthFilter, erro padronizado RFC 9457 (ErrorEnvelope), endpoints /v1/users (incluindo exclusão LGPD 204) e /v1/items, além de INSERT ... ON CONFLICT (tenant\_id, idempotency\_key) DO NOTHING RETURNING \* em /v1/events e /v1/events/batch.

Na iteração atual (Milestone M2 concluída — v0.2.0, Motor de Clustering Espaço-Temporal SMILE e Harness de Benchmark Cronológico), o núcleo inteligente de recomendação foi entregue e avaliado quantitativamente sem vazamento temporal:

1. Engenharia de Atributos e Motor SMILE Verificado por Contrato (lp-domain, lp-engine-baseline, lp-engine-smile): Implementação de SpatioTemporalFeatures em Java puro, ColdStartLadder, ResilientScoringEngine, SmileClusteringProvider (DBSCAN espacial com distância Haversine em 150 m via SpatialPlaceClusterer + DBSCAN temporal 5D) e SmileScoringEngine, todos aprovados na suíte compartilhada ScoringEngineContractTest e validados em integração completa PostGIS nos endpoints POST /v1/recommendations/query e GET /v1/users/{external\_user\_id}/clusters.
1. Benchmark Experimental Cronológico (lp-simulator — semente 20261209, 8 semanas, 20 personas sintéticas, 1.430 eventos): A avaliação executada sobre 4 perfis contrastantes (*Manaus Commuter*, *Night Shift* cruzando a meia-noite 23:50–00:20, *Food Delivery* multi-vertical e *Habit Drift* com mudança de emprego na semana 5) demonstrou superioridade expressiva sobre o controle não contextual (referência da v1.0) mantendo latência p95 ≤ 2,5 ms (40x abaixo da meta de 100 ms):

| Regime Experimental | Motor Avaliado | Consultas | HR@1 | HR@3 | MRR | NDCG@5 | Latência p95 (ms) | | --- | --- | --- | --- | --- | --- | --- | --- | | Holdout Congelado (70% treino / 30% teste) | uncontextual-popularity-control | 441 | 24,94% | 37,41% | 0,3577 | 0,4106 | 0,049 | | Holdout Congelado (70% treino / 30% teste) | baseline-v1 (Tier 0) | 441 | 78,91% | 96,15% | 0,8781 | 0,9085 | 0,700 | | Holdout Congelado (70% treino / 30% teste) | smile-st-cluster-v1 (Tier 1) | 441 | 78,91% | 95,92% | 0,8779 | 0,9084 | 2,458 | | Replay Prequencial Online (30% warm-up / 70% stream) | uncontextual-popularity-control | 1.004 | 25,40% | 45,32% | 0,3885 | 0,4534 | 0,009 | | Replay Prequencial Online (30% warm-up / 70% stream) | baseline-v1 (Tier 0) | 1.004 | 86,25% | 93,13% | 0,9102 | 0,9303 | 0,102 | | Replay Prequencial Online (30% warm-up / 70% stream) | smile-st-cluster-v1 (Tier 1) | 1.004 | 88,75% | 92,73% | 0,9215 | 0,9386 | 1,024 |

No detalhamento por arquétipo sob *replay prequencial online*, o smile-st-cluster-v1 atingiu 100,00% de HR@1 tanto no turno noturno cruzando a meia-noite quanto no vertical *Food Delivery*, 75,18% de HR@1 no comutador de Manaus e 83,93% de HR@1 no cenário de mudança de hábito (*Habit Drift*, superando os 75,00% do *baseline* e os 50,00% do controle popular).

Na Milestone M3 concluída (v0.3.0 — PWA Unificado em Flutter WebAssembly, Vitrine de Mobilidade e Laboratório Time-Travel), a interface unificada tornou-se plenamente interativa e verificada para WebAssembly e dispositivos móveis:

1. Design System Adaptativo, Localização e Contrato Desacoplado (core\_design, core\_contracts): Implementação dos temas escuro e claro de alto contraste, alternância dinâmica entre Português (PT-BR) e Inglês (EN-US), e ampliação do RecommendationGateway (queryRecommendations, recordEvent, recordFeedback e fetchUserClusters) com HttpRecommendationGateway (pronto para /v1) e MockRecommendationGateway determinístico com aprendizado em memória por sessão.
1. Vitrine de Mobilidade com Mapa OpenStreetMap, *Time-Travel Lab* e Alternância Multi-Vertical (feature\_mobility, feature\_simulator, feature\_verticals): Entrega de layout adaptativo (*split* lado a lado em telas largas ≥ 940 px para projeções de extensão; abas inferiores responsivas em smartphones), mapa interativo flutter\_map plotando origem e marcadores ranqueados com halos de *clusters* DBSCAN, controle deslizante de horário (00:00–23:59), dias da semana, seletor de personas (*Comutador Manaus*, *Plantão Noturno*, *Novo Usuário Cold-Start*), Inspetor de Clusters ao vivo e seletor entre Mobilidade, Delivery e Saúde/Bem-estar.
1. Qualidade Estática, Testes de Widget e Compilação WebAssembly (flutter analyze, flutter test, flutter build web --wasm): Zero alertas sob flutter analyze --fatal-infos (compatível com Flutter 3.50.2 / package:material\_ui), testes unitários e de widget cobrindo alternância temporal (07:30 ↔ 19:30), troca multi-vertical, feedback em 1 toque, tradução e layout responsivo estreito (420 × 840 px) sem *overflow*, e empacotamento PWA WebAssembly bem-sucedido (main.dart.wasm + fallback main.dart.js).

Na Milestone M4 concluída (v0.4.0 — Ciclo Fechado de Feedback, Cache Caffeine e Adaptadores Nativos Mobile), o ecossistema fechou o laço completo entre serviço, observabilidade e clientes nativos Android/iOS e PWA:

1. Ingestão de Feedback em Ciclo Fechado e Telemetria Online (lp-persistence, lp-api): Criação da migração Flyway V2 para indexação temporal de *feedback*, implementação de POST /v1/feedback (201 Created para impression, accepted, dismissed e overridden), endpoint GET /v1/metrics/summary isolado por *tenant* (taxas de aceitação @1 e @K, taxa de *fallback*, taxa de acerto em cache e percentis p50/p95) e exportação Micrometer/Prometheus em /q/metrics.
1. Cache de Perfis com Caffeine e Decorador FeedbackAdjuster (lp-engine-api, lp-api): Inclusão de ServingProfileCache (quarkus-cache com Caffeine limitado para histórico do usuário, coorte do *tenant* e janela de *feedback*) com invalidação explícita em novos eventos, atualizações de catálogo, novos feedbacks e exclusão LGPD — sustentando consultas quentes em < 25 ms (latency\_p50\_ms verificado abaixo desse limiar nos testes @QuarkusTest). Adicionalmente, o decorador puro Java FeedbackAdjuster aplica *cooldown* temporário (0,10× em janela de 6 h) sobre itens explicitamente dispensados (feedback\_dismiss\_cooldown), reordenando alternativas imediatamente no topo do ranking.
1. Alvos Nativos Android/iOS, LocationContextPort e Outbox Offline Idempotente (apps/client): Geração dos alvos nativos android/ (com manifesto de permissões e network\_security\_config.xml) e ios/ (Info.plist com NSLocationWhenInUseUsageDescription), encapsulamento de GPS real via LocationContextPort (GeolocatorLocationAdapter compatível com Wasm e mobile com fallback automático para o pino do simulador), e introdução do decorador OutboxRecommendationGateway sobre SharedPreferences garantindo enfileiramento offline e sincronização idempotente (idempotency\_key).

Na Milestone M5 concluída (v1.0.0 — Empacotamento Enxuto de Produção, Verificação E2E e Kit de Extensão), a plataforma alcançou maturidade operacional e reprodutibilidade completa para implantação em servidores de baixo custo ou demonstração em banca:

1. Pilha Contêinerizada Enxuta e Seeder Automatizado (infra/, make up-demo): Construção multiestágio de imagens otimizadas (backend/Dockerfile sobre eclipse-temurin:21-jre-alpine com -Xmx160m e Virtual Threads; infra/nginx/Dockerfile compilando o PWA em Flutter 3.50.2 WebAssembly com cabeçalhos COOP/COEP credentialless e proxy reverso /v1/\*), acompanhada do *seeder* idempotente para os três verticais de demonstração (*Mobilidade*, *Delivery* e *Saúde*).
1. Validação Ponta a Ponta de Latência e Orçamento de Memória (make verify-e2e): A bateria automatizada em contêineres ativos (Podman/Docker Compose) comprovou o ciclo completo desde *fallback* de coorte/*cold-start* até exclusão LGPD (204/404), atingindo sobre 40 requisições sequenciais HTTP via proxy Nginx → Quarkus → Caffeine/SMILE latência mediana p50 = 4,76 ms e p95 = 6,12 ms (mais de 16× abaixo do limite de 100 ms), mantendo o consumo agregado de memória RAM de toda a pilha em 290,43 MiB (32,56 MiB no PostgreSQL/PostGIS, 244,52 MiB na API Quarkus JVM e 13,35 MiB no gateway Nginx — confortavelmente abaixo do teto de 350 MiB e eliminando a dependência financeira do GCP AlloyDB da versão 1.0).
1. Congelamento dos Contratos /v1 e Guia de Extensibilidade (.kb/architecture/01-extensibility-and-onboarding.md): Promoção formal dos contratos OpenAPI 3.1 e SPI puro Java para Active v1.0.0, acompanhada de guia prático de integração para parceiros externos em 5 minutos e roteiro arquitetural para acoplamento de novos motores ScoringEngine (como ONNX Runtime).

---

## 5. Considerações Finais e Trabalhos Futuros

O La Passion 2.0 (v1.0.0) cumpre integralmente a proposta de transformar o protótipo inicial de recomendação comportamental em uma plataforma Recommendation-as-a-Service (RaaS) multi-tenant, privativa por design (LGPD), explicável e financeiramente sustentável. Ao integrar modelagem espaço-temporal cíclica (sen/cos), agrupamento geodésico via SMILE DBSCAN, adaptação em ciclo fechado (FeedbackAdjuster), cache Caffeine, cliente unificado Flutter WebAssembly / Android / iOS com fila offline idempotente e contêineres operando em 290,43 MiB de RAM com latência HTTP p95 de 6,12 ms, o projeto entrega um ecossistema robusto tanto para uso acadêmico em extensão universitária quanto para adoção por novos sistemas parceiros.

Como continuidade estruturada na Fase 2 do projeto (Milestones M6 a M10 rumo à v2.0.0, formalizadas nos registros ADR-004 e ADR-005), o roteiro evolutivo expande a fronteira hexagonal ScoringEngine em três frentes integradas: (1) Aprendizado em Duas Velocidades (*Two-Speed Learning*), combinando adaptação online imediata de pesos contextuais por usuário (OnlinePreferenceLearner via bandido contextual LinUCB) ao treinamento supervisionado por *tenant* em Python (LightGBM exportado para artefatos portáveis .onnx com validação Champion/Challenger e inferência JVM via lp-engine-onnx); (2) Plano de Controle Multi-Tenant Configurável (TenantConfig e Estúdio Multi-Tenant no Flutter), permitindo que múltiplos *tenants* operem simultaneamente com políticas espaciais, janelas de memória, taxas de exploração e modelos independentes; e (3) Implantação *Serverless* na Google Cloud coexistindo com o Modo Demo, utilizando Cloud Run Services, Cloud Run Jobs sob demanda/agendados para treinamento a custo ocioso zero, Cloud Storage como registro versionado de modelos e Cloud SQL para PostgreSQL/PostGIS com automação *FinOps* de pausa e retomada — consolidando a base para estudos longitudinais com usuários reais em Manaus.

---

## Referências

OYEWOLE, Gbeminiyi John; THOPIL, George Alex. Data clustering: application and trends. Artificial Intelligence Review, v. 56, p. 6439–6475, 2023. Disponível em: [https://link.springer.com/article/10.1007/s10462-022-10325-y](https://link.springer.com/article/10.1007/s10462-022-10325-y). Acesso em: 9 dez. 2026.

PUTZIER, M. et al. Implementation of cloud computing in the German healthcare system. npj Digital Medicine, v. 7, n. 12, 2024. Disponível em: [https://doi.org/10.1038/s41746-024-01000-3](https://doi.org/10.1038/s41746-024-01000-3). Acesso em: 9 dez. 2026.

SANGÜESA, R.; GUERSENZVAIG, A. AI as a Design Material: Dealing with New Agencies. Temes de Disseny, Elisava Barcelona School of Design and Engineering, n. 35, p. 6–25, 2019. Disponível em: [https://doi.org/10.46467/TdD35.2019.6-25](https://doi.org/10.46467/TdD35.2019.6-25). Acesso em: 9 dez. 2026.
