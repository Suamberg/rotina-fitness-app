package com.rotinafitness.app.domain.model

object ExerciseCatalogSeed {

    val exercises: List<ExerciseGuide> = listOf(
        ExerciseGuide(
            slug = "barbell-bench-press",
            namePt = "Supino Reto com Barra",
            aliasesPt = listOf("supino reto", "supino barra", "bench press", "supino reto barra"),
            category = "strength",
            equipment = "Barra e banco reto",
            primaryMuscles = listOf("Peitoral maior"),
            secondaryMuscles = listOf("Deltoide anterior", "Tríceps"),
            instructionsPt = listOf(
                "Deite no banco com os pés firmes no chão e os olhos abaixo da barra.",
                "Retraia e abaixe as escápulas, mantendo leve arco natural na lombar.",
                "Segure a barra um pouco além da largura dos ombros e retire do suporte.",
                "Desça a barra de forma controlada até tocar levemente a linha do meio do peito.",
                "Empurre de volta para cima mantendo os cotovelos em ~45° em relação ao tronco."
            ),
            commonMistakesPt = listOf(
                "Abrir demais os cotovelos (90°), sobrecarregando os ombros.",
                "Tirar o quadril do banco durante a subida.",
                "Quicar a barra no peito em vez de controlar a fase excêntrica."
            )
        ),
        ExerciseGuide(
            slug = "incline-dumbbell-press",
            namePt = "Supino Inclinado com Halteres",
            aliasesPt = listOf("supino inclinado", "supino inclinado halter", "supino 45 halteres", "incline dumbbell press"),
            category = "strength",
            equipment = "Halteres e banco inclinado (30°–45°)",
            primaryMuscles = listOf("Peitoral superior"),
            secondaryMuscles = listOf("Deltoide anterior", "Tríceps"),
            instructionsPt = listOf(
                "Ajuste o banco entre 30° e 45° e apoie os halteres sobre as coxas.",
                "Deite levando os halteres à linha dos ombros, com escápulas retraídas.",
                "Desça os halteres lateralmente até sentir alongamento confortável no peitoral.",
                "Empurre para cima em arco suave até estender os braços sem bater os halteres."
            ),
            commonMistakesPt = listOf(
                "Usar inclinação excessiva (>45°), jogando o foco para os ombros.",
                "Descer os cotovelos atrás da linha do banco perdendo estabilidade."
            )
        ),
        ExerciseGuide(
            slug = "machine-pec-deck",
            namePt = "Crucifixo na Máquina",
            aliasesPt = listOf("crucifixo maquina", "peck deck", "voador", "crucifixo voador", "pec deck"),
            category = "strength",
            equipment = "Máquina Pec Deck / Voador",
            primaryMuscles = listOf("Peitoral maior"),
            secondaryMuscles = listOf("Deltoide anterior"),
            instructionsPt = listOf(
                "Ajuste a altura do banco para que os punhos fiquem alinhados ao meio do peito.",
                "Apoie as costas firmes no encosto e mantenha leve flexão nos cotovelos.",
                "Feche os braços à frente contraindo o peitoral por 1 segundo.",
                "Retorne lentamente sem deixar os pesos baterem no suporte."
            ),
            commonMistakesPt = listOf(
                "Arredondar os ombros para frente no final do movimento.",
                "Usar impulso do tronco para fechar os braços."
            )
        ),
        ExerciseGuide(
            slug = "lat-pulldown",
            namePt = "Puxada Alta Frontal",
            aliasesPt = listOf("puxada frente", "puxada alta", "pulley frente", "puxada aberta", "lat pulldown"),
            category = "strength",
            equipment = "Polia alta com barra longa",
            primaryMuscles = listOf("Latíssimo do dorso"),
            secondaryMuscles = listOf("Bíceps", "Romboides", "Trapézio inferior"),
            instructionsPt = listOf(
                "Ajuste o apoio de coxa para manter o quadril travado no banco.",
                "Segure a barra um pouco além da largura dos ombros com pegada pronada.",
                "Inicie deprimindo os ombros e puxe a barra em direção ao topo do peito.",
                "Mantenha o peito aberto e retorne estendendo totalmente os braços com controle."
            ),
            commonMistakesPt = listOf(
                "Balançar demais o tronco para trás usando o peso do corpo.",
                "Puxar a barra atrás da nuca (aumenta risco de lesão no ombro)."
            )
        ),
        ExerciseGuide(
            slug = "barbell-bent-over-row",
            namePt = "Remada Curvada com Barra",
            aliasesPt = listOf("remada curvada", "remada barra", "bent over row", "remada pronada"),
            category = "strength",
            equipment = "Barra olímpica ou reta",
            primaryMuscles = listOf("Dorsais", "Meio das costas"),
            secondaryMuscles = listOf("Bíceps", "Lombar (estabilização)", "Deltoide posterior"),
            instructionsPt = listOf(
                "Segure a barra na largura dos ombros e flexione levemente os joelhos.",
                "Empurre o quadril para trás inclinando o tronco em ~45° com coluna neutra.",
                "Puxe a barra em direção ao umbigo apertando as escápulas atrás.",
                "Desça de forma controlada mantendo o abdômen contraído."
            ),
            commonMistakesPt = listOf(
                "Arredondar a lombar durante a execução.",
                "Ficar ereto demais transformando o movimento em encolhimento."
            )
        ),
        ExerciseGuide(
            slug = "seated-cable-row",
            namePt = "Remada Baixa no Triângulo",
            aliasesPt = listOf("remada baixa", "remada triangulo", "remada polia baixa", "remada sentada", "cable row"),
            category = "strength",
            equipment = "Polia baixa com triângulo",
            primaryMuscles = listOf("Latíssimo do dorso", "Romboides"),
            secondaryMuscles = listOf("Bíceps", "Trapézio médio"),
            instructionsPt = listOf(
                "Sente com os joelhos semiflexionados e coluna ereta.",
                "Segure o triângulo e alongue levemente os ombros à frente sem curvar a lombar.",
                "Puxe o pegador até a região do abdômen aproximando as escápulas.",
                "Retorne devagar controlando o peso até a extensão dos braços."
            ),
            commonMistakesPt = listOf(
                "Usar balanço de ida e volta da lombar.",
                "Elevar os ombros em direção às orelhas."
            )
        ),
        ExerciseGuide(
            slug = "barbell-back-squat",
            namePt = "Agachamento Livre com Barra",
            aliasesPt = listOf("agachamento livre", "agachamento barra", "squat", "agachamento"),
            category = "strength",
            equipment = "Barra e rack de agachamento",
            primaryMuscles = listOf("Quadríceps", "Glúteos"),
            secondaryMuscles = listOf("Posteriores de coxa", "Core", "Eretores da espinha"),
            instructionsPt = listOf(
                "Apoie a barra no trapézio superior e posicione os pés na largura dos ombros.",
                "Inspire fundo travando o abdômen (bracing).",
                "Inicie o movimento flexionando quadril e joelhos juntos, joelhos alinhados às pontas dos pés.",
                "Desça pelo menos até a linha do quadril paralela aos joelhos, mantendo os calcanhares no chão.",
                "Suba empurrando o chão e mantendo o peito erguido."
            ),
            commonMistakesPt = listOf(
                "Deixar os joelhos caírem para dentro (valgo dinâmico).",
                "Tirar os calcanhares do chão durante a descida.",
                "Perder a firmeza lombar no ponto mais baixo."
            )
        ),
        ExerciseGuide(
            slug = "leg-press-45",
            namePt = "Leg Press 45°",
            aliasesPt = listOf("leg 45", "leg press", "leg press 45 graus", "leg"),
            category = "strength",
            equipment = "Máquina Leg Press 45°",
            primaryMuscles = listOf("Quadríceps", "Glúteos"),
            secondaryMuscles = listOf("Posteriores de coxa"),
            instructionsPt = listOf(
                "Apoie lombar e cabeça totalmente no encosto e posicione os pés na plataforma na largura dos ombros.",
                "Destrave a máquina e mantenha leve flexão nos joelhos no topo.",
                "Desça controladamente até cerca de 90° ou até o limite sem tirar o quadril do banco.",
                "Empurre a plataforma estendendo as pernas sem hiperextender (travar) os joelhos."
            ),
            commonMistakesPt = listOf(
                "Descer demais e descolar o quadril/sacro do encosto.",
                "Travar os joelhos com força no topo do movimento."
            )
        ),
        ExerciseGuide(
            slug = "leg-extension",
            namePt = "Cadeira Extensora",
            aliasesPt = listOf("extensora", "cadeira extensora", "leg extension"),
            category = "strength",
            equipment = "Máquina cadeira extensora",
            primaryMuscles = listOf("Quadríceps"),
            secondaryMuscles = listOf("Reto femoral"),
            instructionsPt = listOf(
                "Ajuste o encosto para que a parte de trás dos joelhos fique alinhada ao eixo da máquina.",
                "Apoie o rolo logo acima dos tornozelos e segure as alças laterais.",
                "Estenda os joelhos até o topo segurando a contração por 1 segundo.",
                "Desça devagar sem deixar os pesos baterem."
            ),
            commonMistakesPt = listOf(
                "Chutar o peso com impulso.",
                "Descolar o quadril do banco durante a subida."
            )
        ),
        ExerciseGuide(
            slug = "lying-leg-curl",
            namePt = "Mesa Flexora",
            aliasesPt = listOf("mesa flexora", "flexora deitado", "flexora", "leg curl"),
            category = "strength",
            equipment = "Máquina mesa flexora",
            primaryMuscles = listOf("Posteriores de coxa (isquiotibiais)"),
            secondaryMuscles = listOf("Panturrilhas"),
            instructionsPt = listOf(
                "Deite de bruços alinhando os joelhos logo abaixo da borda do banco.",
                "Posicione o rolo atrás dos tornozelos e firme o quadril contra o banco.",
                "Flexione os joelhos trazendo os pés em direção aos glúteos.",
                "Retorne lentamente mantendo tensão no posterior de coxa."
            ),
            commonMistakesPt = listOf(
                "Levantar o quadril do banco para facilitar a flexão.",
                "Soltar o peso de uma vez na descida."
            )
        ),
        ExerciseGuide(
            slug = "barbell-stiff",
            namePt = "Stiff com Barra",
            aliasesPt = listOf("stiff", "stiff barra", "romanian deadlift", "rdl"),
            category = "strength",
            equipment = "Barra olímpica ou reta",
            primaryMuscles = listOf("Posteriores de coxa", "Glúteos"),
            secondaryMuscles = listOf("Lombar", "Antebraços"),
            instructionsPt = listOf(
                "Segure a barra à frente das coxas com pés na largura do quadril.",
                "Mantenha joelhos quase estendidos (destravados) e escápulas firmes.",
                "Deslize a barra rente às pernas empurrando o quadril para trás até sentir alongamento nos posteriores.",
                "Retorne contraindo os glúteos sem arquear a lombar para trás no topo."
            ),
            commonMistakesPt = listOf(
                "Afastar a barra do corpo (sobrecarrega a lombar).",
                "Arredondar as costas tentando tocar a barra no chão."
            )
        ),
        ExerciseGuide(
            slug = "dumbbell-shoulder-press",
            namePt = "Desenvolvimento com Halteres",
            aliasesPt = listOf("desenvolvimento halter", "desenvolvimento ombro", "desenvolvimento sentado", "shoulder press"),
            category = "strength",
            equipment = "Halteres e banco 90°",
            primaryMuscles = listOf("Deltoide anterior", "Deltoide medial"),
            secondaryMuscles = listOf("Tríceps", "Trapézio"),
            instructionsPt = listOf(
                "Sente com as costas apoiadas no banco vertical e abdômen ativo.",
                "Posicione os halteres na altura das orelhas com cotovelos levemente à frente do tronco.",
                "Empurre os halteres para cima até quase estender totalmente os cotovelos.",
                "Desça sob controle até a altura das orelhas novamente."
            ),
            commonMistakesPt = listOf(
                "Arquear excessivamente a lombar para empurrar mais carga.",
                "Abrir os cotovelos totalmente para trás na linha das orelhas."
            )
        ),
        ExerciseGuide(
            slug = "dumbbell-lateral-raise",
            namePt = "Elevação Lateral com Halteres",
            aliasesPt = listOf("elevacao lateral", "lateral ombro", "elevação lateral halteres", "lateral raise"),
            category = "strength",
            equipment = "Par de halteres",
            primaryMuscles = listOf("Deltoide medial"),
            secondaryMuscles = listOf("Trapézio superior"),
            instructionsPt = listOf(
                "Fique em pé com leve inclinação do tronco à frente e joelhos soltos.",
                "Mantenha cotovelos levemente flexionados e punhos neutros.",
                "Eleve os braços lateralmente até a altura dos ombros guiando pelos cotovelos.",
                "Desça devagar controlando o retorno até ao lado das coxas."
            ),
            commonMistakesPt = listOf(
                "Dar impulso com o quadril (roubar no movimento).",
                "Subir os halteres muito acima dos ombros encolhendo o trapézio."
            )
        ),
        ExerciseGuide(
            slug = "barbell-biceps-curl",
            namePt = "Rosca Direta com Barra",
            aliasesPt = listOf("rosca direta", "rosca barra", "biceps barra", "rosca direta w"),
            category = "strength",
            equipment = "Barra reta ou W",
            primaryMuscles = listOf("Bíceps braquial"),
            secondaryMuscles = listOf("Braquial", "Antebraços"),
            instructionsPt = listOf(
                "Em pé, segure a barra com pegada supinada na largura dos ombros.",
                "Fixe os cotovelos próximos às laterais do tronco.",
                "Flexione os braços trazendo a barra até a altura do peito sem balançar as costas.",
                "Desça totalmente de forma controlada."
            ),
            commonMistakesPt = listOf(
                "Jogar os cotovelos muito para frente no final da subida.",
                "Usar balanço da lombar para iniciar a repetição."
            )
        ),
        ExerciseGuide(
            slug = "triceps-pushdown",
            namePt = "Tríceps Pulley na Polia",
            aliasesPt = listOf("triceps pulley", "triceps corda", "triceps polia", "pulley triceps", "pushdown"),
            category = "strength",
            equipment = "Polia alta (barra reta ou corda)",
            primaryMuscles = listOf("Tríceps braquial"),
            secondaryMuscles = listOf("Antebraços"),
            instructionsPt = listOf(
                "Posicione-se frente à polia com leve inclinação do tronco e abdômen firme.",
                "Trave os cotovelos ao lado do corpo.",
                "Empurre o pegador para baixo até estender completamente os cotovelos.",
                "Retorne subindo apenas o antebraço até pouco acima de 90°."
            ),
            commonMistakesPt = listOf(
                "Deixar os cotovelos subirem e abrirem durante o movimento.",
                "Usar o peso do corpo empurrando a barra de cima para baixo."
            )
        ),
        ExerciseGuide(
            slug = "forearm-plank",
            namePt = "Prancha Abdominal",
            aliasesPt = listOf("prancha", "prancha isometrica", "abdominal prancha", "plank"),
            category = "core",
            equipment = "Colchonete (peso corporal)",
            primaryMuscles = listOf("Reto abdominal", "Transverso do abdômen"),
            secondaryMuscles = listOf("Oblíquos", "Glúteos", "Ombros"),
            instructionsPt = listOf(
                "Apoie os antebraços no chão com os cotovelos diretamente abaixo dos ombros.",
                "Estenda as pernas formando uma linha reta da cabeça aos calcanhares.",
                "Contraia abdômen e glúteos ao mesmo tempo mantendo respiração fluida.",
                "Sustente a posição pelo tempo prescrito sem deixar o quadril cair."
            ),
            commonMistakesPt = listOf(
                "Deixar a lombar ceder em direção ao chão.",
                "Subir demais o quadril em formato de pirâmide."
            )
        ),
        ExerciseGuide(
            slug = "standing-calf-raise",
            namePt = "Panturrilha em Pé na Máquina",
            aliasesPt = listOf("panturrilha em pe", "panturrilha maquina", "gemeos em pe", "calf raise"),
            category = "strength",
            equipment = "Máquina de panturrilha em pé ou degrau",
            primaryMuscles = listOf("Gastrocnêmio"),
            secondaryMuscles = listOf("Sóleo"),
            instructionsPt = listOf(
                "Apoie os ombros nas almofadas e a ponta dos pés na plataforma.",
                "Desça lentamente os calcanhares até sentir alongamento total na panturrilha.",
                "Suba ficando na ponta dos pés e segure 1 segundo no topo.",
                "Controle a descida sem quicar no final da amplitude."
            ),
            commonMistakesPt = listOf(
                "Fazer repetições curtas e rápidas usando efeito mola do tendão.",
                "Flexionar os joelhos durante a subida."
            )
        ),
        ExerciseGuide(
            slug = "barbell-hip-thrust",
            namePt = "Elevação Pélvica com Barra",
            aliasesPt = listOf("elevacao pelvica", "hip thrust", "gluteo barra", "elevação pélvica barra"),
            category = "strength",
            equipment = "Barra, almofada protetora e banco",
            primaryMuscles = listOf("Glúteo máximo"),
            secondaryMuscles = listOf("Posteriores de coxa", "Core"),
            instructionsPt = listOf(
                "Apoie a parte inferior das escápulas no banco e posicione a barra sobre o quadril.",
                "Mantenha os pés firmes no chão para que os joelhos formem ~90° no topo.",
                "Empurre o quadril para cima contraindo fortemente os glúteos.",
                "Segure 1 segundo no topo mantendo o queixo levemente recolhido e desça sob controle."
            ),
            commonMistakesPt = listOf(
                "Hiperextender a lombar em vez de finalizar a extensão pelo quadril.",
                "Deixar os pés muito próximos ou muito afastados, mudando o foco dos glúteos."
            )
        ),
        ExerciseGuide(
            slug = "hammer-curl",
            namePt = "Rosca Martelo com Halteres",
            aliasesPt = listOf("rosca martelo", "martelo halteres", "hammer curl", "biceps martelo"),
            category = "strength",
            equipment = "Par de halteres",
            primaryMuscles = listOf("Braquial", "Braquiorradial"),
            secondaryMuscles = listOf("Bíceps braquial"),
            instructionsPt = listOf(
                "Segure um halter em cada mão com pegada neutra (palmas voltadas uma para a outra).",
                "Mantenha os cotovelos estabilizados ao lado do tronco.",
                "Flexione os cotovelos trazendo os halteres em direção aos ombros.",
                "Desça lentamente mantendo a postura ereta."
            ),
            commonMistakesPt = listOf(
                "Girar os punhos para cima durante a execução.",
                "Balançar o tronco para levantar cargas altas."
            )
        ),
        ExerciseGuide(
            slug = "skull-crusher",
            namePt = "Tríceps Testa com Barra W",
            aliasesPt = listOf("triceps testa", "testa barra w", "skull crusher", "triceps testa barra"),
            category = "strength",
            equipment = "Barra W (ou halteres) e banco reto",
            primaryMuscles = listOf("Tríceps braquial (cabeça longa)"),
            secondaryMuscles = listOf("Antebraços"),
            instructionsPt = listOf(
                "Deite no banco segurando a barra W acima do peito com braços estendidos.",
                "Incline levemente os braços para trás para manter tensão contínua no tríceps.",
                "Flexione apenas os cotovelos descendo a barra até próximo da testa ou topo da cabeça.",
                "Estenda os cotovelos retornando à posição inicial com controle."
            ),
            commonMistakesPt = listOf(
                "Abrir excessivamente os cotovelos para fora.",
                "Movimentar os ombros para frente e para trás durante a série."
            )
        ),
        ExerciseGuide(
            slug = "incline-dumbbell-fly",
            namePt = "Crucifixo Inclinado com Halteres",
            aliasesPt = listOf("crucifixo inclinado", "crucifixo halter inclinado", "incline fly"),
            category = "strength",
            equipment = "Halteres e banco inclinado (30°)",
            primaryMuscles = listOf("Peitoral superior"),
            secondaryMuscles = listOf("Deltoide anterior"),
            instructionsPt = listOf(
                "Ajuste o banco em cerca de 30° e mantenha os halteres unidos acima do peito.",
                "Com leve flexão fixa nos cotovelos, abra os braços lateralmente em arco amplo.",
                "Desça até sentir alongamento confortável do peitoral sem forçar o ombro.",
                "Feche os braços imaginando abraçar uma árvore grande."
            ),
            commonMistakesPt = listOf(
                "Descer demais abaixo da linha dos ombros com carga excessiva.",
                "Flexionar demais os cotovelos transformando o exercício em supino."
            )
        ),
        ExerciseGuide(
            slug = "assisted-pull-up",
            namePt = "Barra Fixa ou Graviton",
            aliasesPt = listOf("barra fixa", "graviton", "pull up", "barra fixa assistida"),
            category = "strength",
            equipment = "Barra fixa ou máquina Graviton",
            primaryMuscles = listOf("Latíssimo do dorso"),
            secondaryMuscles = listOf("Bíceps", "Romboides", "Core"),
            instructionsPt = listOf(
                "Segure a barra com pegada pronada um pouco além da largura dos ombros.",
                "Inicie puxando as escápulas para baixo e mantendo o abdômen firme.",
                "Suba levando o peito em direção à barra até o queixo ultrapassá-la.",
                "Desça de forma lenta e controlada até estender completamente os braços."
            ),
            commonMistakesPt = listOf(
                "Usar balanço de pernas (kipping) quando o objetivo é hipertrofia.",
                "Encurtar o movimento sem estender os braços embaixo."
            )
        ),
        ExerciseGuide(
            slug = "dumbbell-lunge",
            namePt = "Afundo com Halteres",
            aliasesPt = listOf("afundo", "afundo halteres", "passada", "lunge", "bulgaro"),
            category = "strength",
            equipment = "Par de halteres",
            primaryMuscles = listOf("Quadríceps", "Glúteos"),
            secondaryMuscles = listOf("Posteriores de coxa", "Core"),
            instructionsPt = listOf(
                "Em pé com um halter em cada mão, dê um passo largo para frente.",
                "Desça o quadril verticalmente até ambos os joelhos ficarem próximos de 90°.",
                "Mantenha o joelho da frente alinhado à ponta do pé e o tronco firme.",
                "Empurre o chão com o calcanhar da perna da frente para retornar."
            ),
            commonMistakesPt = listOf(
                "Dar um passo curto demais sobrecarregando o joelho da frente.",
                "Inclinar excessivamente o tronco para frente perdendo equilíbrio."
            )
        ),
        ExerciseGuide(
            slug = "abdominal-crunch",
            namePt = "Abdominal Supra no Solo",
            aliasesPt = listOf("abdominal supra", "abdominal solo", "crunch", "abdominal"),
            category = "core",
            equipment = "Colchonete (peso corporal)",
            primaryMuscles = listOf("Reto abdominal"),
            secondaryMuscles = listOf("Oblíquos"),
            instructionsPt = listOf(
                "Deite de costas com joelhos flexionados e pés apoiados no chão.",
                "Apoie as pontas dos dedos levemente atrás da cabeça ou cruze os braços no peito.",
                "Flexione a coluna elevando apenas os ombros e escápulas do chão enquanto solta o ar.",
                "Desça devagar mantendo tensão no abdômen sem relaxar totalmente a cabeça."
            ),
            commonMistakesPt = listOf(
                "Puxar o pescoço com as mãos durante a subida.",
                "Subir o tronco inteiro com impulso (sobrecarregando flexores do quadril)."
            )
        )
    )

    val shareTemplates: Map<String, WorkoutImportPayload> = mapOf(
        "TR-2026" to WorkoutImportPayload(
            title = "Hipertrofia ABC (Personal Modelo)",
            trainerName = "Prof. Marcos Silva",
            days = listOf(
                ImportedDayDto(
                    label = "A",
                    name = "Peito, Ombro e Tríceps",
                    weekdays = listOf(1, 4),
                    exercises = listOf(
                        ImportedExerciseDto("Supino reto com barra", "barbell-bench-press", 4, "8-10", 90, "Controlar descida em 2 segundos, escápulas retraídas."),
                        ImportedExerciseDto("Supino inclinado halter", "incline-dumbbell-press", 3, "10-12", 75, "Banco em 30 graus, pausa curta embaixo."),
                        ImportedExerciseDto("Crucifixo na máquina", "machine-pec-deck", 3, "12-15", 60, "Segurar 1s no pico de contração."),
                        ImportedExerciseDto("Desenvolvimento com halteres", "dumbbell-shoulder-press", 3, "10", 75, "Não arquear a lombar."),
                        ImportedExerciseDto("Elevação lateral", "dumbbell-lateral-raise", 4, "12-15", 60, "Movimento limpo, sem balançar o tronco."),
                        ImportedExerciseDto("Tríceps pulley", "triceps-pushdown", 3, "12", 60, "Cotovelos fixos ao lado do corpo.")
                    )
                ),
                ImportedDayDto(
                    label = "B",
                    name = "Costas, Bíceps e Core",
                    weekdays = listOf(2, 5),
                    exercises = listOf(
                        ImportedExerciseDto("Puxada frente", "lat-pulldown", 4, "10-12", 75, "Puxar até o topo do peito, abrindo o tórax."),
                        ImportedExerciseDto("Remada curvada barra", "barbell-bent-over-row", 4, "8-10", 90, "Manter coluna neutra durante toda a série."),
                        ImportedExerciseDto("Remada baixa triângulo", "seated-cable-row", 3, "12", 60, "Apertar as escápulas atrás por 1 segundo."),
                        ImportedExerciseDto("Rosca direta barra", "barbell-biceps-curl", 3, "10-12", 60, "Descer totalmente o braço entre repetições."),
                        ImportedExerciseDto("Prancha abdominal", "forearm-plank", 3, "45s", 45, "Abdômen e glúteos contraídos o tempo todo.")
                    )
                ),
                ImportedDayDto(
                    label = "C",
                    name = "Pernas Completo",
                    weekdays = listOf(3, 6),
                    exercises = listOf(
                        ImportedExerciseDto("Agachamento livre", "barbell-back-squat", 4, "8-10", 120, "Profundidade confortável mantendo calcanhares firmes."),
                        ImportedExerciseDto("Leg 45", "leg-press-45", 4, "10-12", 90, "Não travar os joelhos no topo."),
                        ImportedExerciseDto("Cadeira extensora", "leg-extension", 3, "12-15", 60, "Segurar 1s no topo em cada repetição."),
                        ImportedExerciseDto("Mesa flexora", "lying-leg-curl", 3, "12", 60, "Quadril colado no banco."),
                        ImportedExerciseDto("Stiff com barra", "barbell-stiff", 3, "10", 90, "Barra sempre próxima às pernas.")
                    )
                )
            )
        ),
        "INIC-01" to WorkoutImportPayload(
            title = "Adaptação Full Body AB",
            trainerName = "Prof. Ana Souza",
            days = listOf(
                ImportedDayDto(
                    label = "A",
                    name = "Corpo Todo - Foco Empurrar",
                    weekdays = listOf(1, 4),
                    exercises = listOf(
                        ImportedExerciseDto("Agachamento livre", "barbell-back-squat", 3, "12", 75, "Focar primeiro na técnica com carga leve."),
                        ImportedExerciseDto("Supino reto barra", "barbell-bench-press", 3, "12", 75, "Movimento constante e respiração fluida."),
                        ImportedExerciseDto("Puxada frente", "lat-pulldown", 3, "12", 60, "Não puxar atrás da cabeça."),
                        ImportedExerciseDto("Prancha abdominal", "forearm-plank", 3, "30s", 45, "Manter linha reta dos ombros aos calcanhares.")
                    )
                ),
                ImportedDayDto(
                    label = "B",
                    name = "Corpo Todo - Foco Puxar",
                    weekdays = listOf(2, 5),
                    exercises = listOf(
                        ImportedExerciseDto("Leg press 45", "leg-press-45", 3, "12", 75, "Pés na largura dos ombros."),
                        ImportedExerciseDto("Remada baixa triângulo", "seated-cable-row", 3, "12", 60, "Peito aberto e ombros baixos."),
                        ImportedExerciseDto("Desenvolvimento halteres", "dumbbell-shoulder-press", 3, "12", 60, "Subida controlada sem bater os halteres."),
                        ImportedExerciseDto("Mesa flexora", "lying-leg-curl", 3, "12", 60, "Foco na descida lenta.")
                    )
                )
            )
        )
    )

    val sampleWhatsAppMessage: String = """
        Hipertrofia Semana 1
        Treino A - Peito, Ombro e Tríceps
        1. Supino reto barra 4x8-10 90s - controlar descida em 2s
        2. Supino inclinado halter 3x10-12 75s - banco em 30 graus
        3. Elevação lateral 4x15 60s
        4. Tríceps pulley 3x12 60s - cotovelos fixos

        Treino B - Costas e Pernas
        1. Puxada frente 4x10-12 75s - abrir bem o peito
        2. Leg 45 4x12 90s - não travar os joelhos
        3. Stiff barra 3x10 90s
        4. Prancha abdominal 3x45s 45s
    """.trimIndent()
}
