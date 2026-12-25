-- RotinaFitness: Seed em Português (16 exercícios + 2 fichas modelo)
-- Idempotente: pode ser executado múltiplas vezes sem duplicar registros.

insert into public.exercises (
  slug, name_pt, aliases_pt, category, equipment,
  primary_muscles, secondary_muscles, instructions_pt, common_mistakes_pt, media_url
)
values
(
  'barbell-bench-press',
  'Supino Reto com Barra',
  array['supino reto', 'supino barra', 'bench press', 'supino reto barra'],
  'strength', 'Barra e banco reto',
  array['Peitoral maior'], array['Deltoide anterior', 'Tríceps'],
  '["Deite no banco com os pés firmes no chão e os olhos abaixo da barra.","Retraia e abaixe as escápulas, mantendo leve arco natural na lombar.","Segure a barra um pouco além da largura dos ombros e retire do suporte.","Desça a barra de forma controlada até tocar levemente a linha do meio do peito.","Empurre de volta para cima mantendo os cotovelos em ~45° em relação ao tronco."]'::jsonb,
  '["Abrir demais os cotovelos (90°), sobrecarregando os ombros.","Tirar o quadril do banco durante a subida.","Quicar a barra no peito em vez de controlar a fase excêntrica."]'::jsonb,
  null
),
(
  'incline-dumbbell-press',
  'Supino Inclinado com Halteres',
  array['supino inclinado', 'supino inclinado halter', 'supino 45 halteres', 'incline dumbbell press'],
  'strength', 'Halteres e banco inclinado (30°–45°)',
  array['Peitoral superior'], array['Deltoide anterior', 'Tríceps'],
  '["Ajuste o banco entre 30° e 45° e apoie os halteres sobre as coxas.","Deite levando os halteres à linha dos ombros, com escápulas retraídas.","Desça os halteres lateralmente até sentir alongamento confortável no peitoral.","Empurre para cima em arco suave até estender os braços sem bater os halteres."]'::jsonb,
  '["Usar inclinação excessiva (>45°), jogando o foco para os ombros.","Descer os cotovelos atrás da linha do banco perdendo estabilidade."]'::jsonb,
  null
),
(
  'machine-pec-deck',
  'Crucifixo na Máquina',
  array['crucifixo maquina', 'peck deck', 'voador', 'crucifixo voador', 'pec deck'],
  'strength', 'Máquina Pec Deck / Voador',
  array['Peitoral maior'], array['Deltoide anterior'],
  '["Ajuste a altura do banco para que os punhos fiquem alinhados ao meio do peito.","Apoie as costas firmes no encosto e mantenha leve flexão nos cotovelos.","Feche os braços à frente contraindo o peitoral por 1 segundo.","Retorne lentamente sem deixar os pesos baterem no suporte."]'::jsonb,
  '["Arredondar os ombros para frente no final do movimento.","Usar impulso do tronco para fechar os braços."]'::jsonb,
  null
),
(
  'lat-pulldown',
  'Puxada Alta Frontal',
  array['puxada frente', 'puxada alta', 'pulley frente', 'puxada aberta', 'lat pulldown'],
  'strength', 'Polia alta com barra longa',
  array['Latíssimo do dorso'], array['Bíceps', 'Romboides', 'Trapézio inferior'],
  '["Ajuste o apoio de coxa para manter o quadril travado no banco.","Segure a barra um pouco além da largura dos ombros com pegada pronada.","Inicie deprimindo os ombros e puxe a barra em direção ao topo do peito.","Mantenha o peito aberto e retorne estendendo totalmente os braços com controle."]'::jsonb,
  '["Balançar demais o tronco para trás usando o peso do corpo.","Puxar a barra atrás da nuca (aumenta risco de lesão no ombro)."]'::jsonb,
  null
),
(
  'barbell-bent-over-row',
  'Remada Curvada com Barra',
  array['remada curvada', 'remada barra', 'bent over row', 'remada pronada'],
  'strength', 'Barra olímpica ou reta',
  array['Dorsais', 'Meio das costas'], array['Bíceps', 'Lombar (estabilização)', 'Deltoide posterior'],
  '["Segure a barra na largura dos ombros e flexione levemente os joelhos.","Empurre o quadril para trás inclinando o tronco em ~45° com coluna neutra.","Puxe a barra em direção ao umbigo apertando as escápulas atrás.","Desça de forma controlada mantendo o abdômen contraído."]'::jsonb,
  '["Arredondar a lombar durante a execução.","Ficar ereto demais transformando o movimento em encolhimento."]'::jsonb,
  null
),
(
  'seated-cable-row',
  'Remada Baixa no Triângulo',
  array['remada baixa', 'remada triangulo', 'remada polia baixa', 'remada sentada', 'cable row'],
  'strength', 'Polia baixa com triângulo',
  array['Latíssimo do dorso', 'Romboides'], array['Bíceps', 'Trapézio médio'],
  '["Sente com os joelhos semiflexionados e coluna ereta.","Segure o triângulo e alongue levemente os ombros à frente sem curvar a lombar.","Puxe o pegador até a região do abdômen aproximando as escápulas.","Retorne devagar controlando o peso até a extensão dos braços."]'::jsonb,
  '["Usar balanço de ida e volta da lombar.","Elevar os ombros em direção às orelhas."]'::jsonb,
  null
),
(
  'barbell-back-squat',
  'Agachamento Livre com Barra',
  array['agachamento livre', 'agachamento barra', 'squat', 'agachamento'],
  'strength', 'Barra e rack de agachamento',
  array['Quadríceps', 'Glúteos'], array['Posteriores de coxa', 'Core', 'Eretores da espinha'],
  '["Apoie a barra no trapézio superior e posicione os pés na largura dos ombros.","Inspire fundo travando o abdômen (bracing).","Inicie o movimento flexionando quadril e joelhos juntos, joelhos alinhados às pontas dos pés.","Desça pelo menos até a linha do quadril paralela aos joelhos, mantendo os calcanhares no chão.","Suba empurrando o chão e mantendo o peito erguido."]'::jsonb,
  '["Deixar os joelhos caírem para dentro (valgo dinâmico).","Tirar os calcanhares do chão durante a descida.","Perder a firmeza lombar no ponto mais baixo."]'::jsonb,
  null
),
(
  'leg-press-45',
  'Leg Press 45°',
  array['leg 45', 'leg press', 'leg press 45 graus', 'leg'],
  'strength', 'Máquina Leg Press 45°',
  array['Quadríceps', 'Glúteos'], array['Posteriores de coxa'],
  '["Apoie lombar e cabeça totalmente no encosto e posicione os pés na plataforma na largura dos ombros.","Destrave a máquina e mantenha leve flexão nos joelhos no topo.","Desça controladamente até cerca de 90° ou até o limite sem tirar o quadril do banco.","Empurre a plataforma estendendo as pernas sem hiperextender (travar) os joelhos."]'::jsonb,
  '["Descer demais e descolar o quadril/sacro do encosto.","Travar os joelhos com força no topo do movimento."]'::jsonb,
  null
),
(
  'leg-extension',
  'Cadeira Extensora',
  array['extensora', 'cadeira extensora', 'leg extension'],
  'strength', 'Máquina cadeira extensora',
  array['Quadríceps'], array['Reto femoral'],
  '["Ajuste o encosto para que a parte de trás dos joelhos fique alinhada ao eixo da máquina.","Apoie o rolo logo acima dos tornozelos e segure as alças laterais.","Estenda os joelhos até o topo segurando a contração por 1 segundo.","Desça devagar sem deixar os pesos baterem."]'::jsonb,
  '["Chutar o peso com impulso.","Descolar o quadril do banco durante a subida."]'::jsonb,
  null
),
(
  'lying-leg-curl',
  'Mesa Flexora',
  array['mesa flexora', 'flexora deitado', 'flexora', 'leg curl'],
  'strength', 'Máquina mesa flexora',
  array['Posteriores de coxa (isquiotibiais)'], array['Panturrilhas'],
  '["Deite de bruços alinhando os joelhos logo abaixo da borda do banco.","Posicione o rolo atrás dos tornozelos e firme o quadril contra o banco.","Flexione os joelhos trazendo os pés em direção aos glúteos.","Retorne lentamente mantendo tensão no posterior de coxa."]'::jsonb,
  '["Levantar o quadril do banco para facilitar a flexão.","Soltar o peso de uma vez na descida."]'::jsonb,
  null
),
(
  'barbell-stiff',
  'Stiff com Barra',
  array['stiff', 'stiff barra', 'romanian deadlift', 'rdl'],
  'strength', 'Barra olímpica ou reta',
  array['Posteriores de coxa', 'Glúteos'], array['Lombar', 'Antebraços'],
  '["Segure a barra à frente das coxas com pés na largura do quadril.","Mantenha joelhos quase estendidos (destravados) e escápulas firmes.","Deslize a barra rente às pernas empurrando o quadril para trás até sentir alongamento nos posteriores.","Retorne contraindo os glúteos sem arquear a lombar para trás no topo."]'::jsonb,
  '["Afastar a barra do corpo (sobrecarrega a lombar).","Arredondar as costas tentando tocar a barra no chão."]'::jsonb,
  null
),
(
  'dumbbell-shoulder-press',
  'Desenvolvimento com Halteres',
  array['desenvolvimento halter', 'desenvolvimento ombro', 'desenvolvimento sentado', 'shoulder press'],
  'strength', 'Halteres e banco 90°',
  array['Deltoide anterior', 'Deltoide medial'], array['Tríceps', 'Trapézio'],
  '["Sente com as costas apoiadas no banco vertical e abdômen ativo.","Posicione os halteres na altura das orelhas com cotovelos levemente à frente do tronco.","Empurre os halteres para cima até quase estender totalmente os cotovelos.","Desça sob controle até a altura das orelhas novamente."]'::jsonb,
  '["Arquear excessivamente a lombar para empurrar mais carga.","Abrir os cotovelos totalmente para trás na linha das orelhas."]'::jsonb,
  null
),
(
  'dumbbell-lateral-raise',
  'Elevação Lateral com Halteres',
  array['elevacao lateral', 'lateral ombro', 'elevação lateral halteres', 'lateral raise'],
  'strength', 'Par de halteres',
  array['Deltoide medial'], array['Trapézio superior'],
  '["Fique em pé com leve inclinação do tronco à frente e joelhos soltos.","Mantenha cotovelos levemente flexionados e punhos neutros.","Eleve os braços lateralmente até a altura dos ombros guiando pelos cotovelos.","Desça devagar controlando o retorno até ao lado das coxas."]'::jsonb,
  '["Dar impulso com o quadril (roubar no movimento).","Subir os halteres muito acima dos ombros encolhendo o trapézio."]'::jsonb,
  null
),
(
  'barbell-biceps-curl',
  'Rosca Direta com Barra',
  array['rosca direta', 'rosca barra', 'biceps barra', 'rosca direta w'],
  'strength', 'Barra reta ou W',
  array['Bíceps braquial'], array['Braquial', 'Antebraços'],
  '["Em pé, segure a barra com pegada supinada na largura dos ombros.","Fixe os cotovelos próximos às laterais do tronco.","Flexione os braços trazendo a barra até a altura do peito sem balançar as costas.","Desça totalmente de forma controlada."]'::jsonb,
  '["Jogar os cotovelos muito para frente no final da subida.","Usar balanço da lombar para iniciar a repetição."]'::jsonb,
  null
),
(
  'triceps-pushdown',
  'Tríceps Pulley na Polia',
  array['triceps pulley', 'triceps corda', 'triceps polia', 'pulley triceps', 'pushdown'],
  'strength', 'Polia alta (barra reta ou corda)',
  array['Tríceps braquial'], array['Antebraços'],
  '["Posicione-se frente à polia com leve inclinação do tronco e abdômen firme.","Trave os cotovelos ao lado do corpo.","Empurre o pegador para baixo até estender completamente os cotovelos.","Retorne subindo apenas o antebraço até pouco acima de 90°."]'::jsonb,
  '["Deixar os cotovelos subirem e abrirem durante o movimento.","Usar o peso do corpo empurrando a barra de cima para baixo."]'::jsonb,
  null
),
(
  'forearm-plank',
  'Prancha Abdominal',
  array['prancha', 'prancha isometrica', 'abdominal prancha', 'plank'],
  'core', 'Colchonete (peso corporal)',
  array['Reto abdominal', 'Transverso do abdômen'], array['Oblíquos', 'Glúteos', 'Ombros'],
  '["Apoie os antebraços no chão com os cotovelos diretamente abaixo dos ombros.","Estenda as pernas formando uma linha reta da cabeça aos calcanhares.","Contraia abdômen e glúteos ao mesmo tempo mantendo respiração fluida.","Sustente a posição pelo tempo prescrito sem deixar o quadril cair."]'::jsonb,
  '["Deixar a lombar ceder em direção ao chão.","Subir demais o quadril em formato de pirâmide."]'::jsonb,
  null
)
on conflict (slug) do update set
  name_pt = excluded.name_pt,
  aliases_pt = excluded.aliases_pt,
  category = excluded.category,
  equipment = excluded.equipment,
  primary_muscles = excluded.primary_muscles,
  secondary_muscles = excluded.secondary_muscles,
  instructions_pt = excluded.instructions_pt,
  common_mistakes_pt = excluded.common_mistakes_pt;

-- Fichas compartilháveis prontas para importação por código curto
insert into public.shared_workout_templates (share_code, title, trainer_name, payload)
values
(
  'TR-2026',
  'Hipertrofia ABC (Personal Modelo)',
  'Prof. Marcos Silva',
  '{
    "title": "Hipertrofia ABC (Personal Modelo)",
    "trainer_name": "Prof. Marcos Silva",
    "days": [
      {
        "label": "A",
        "name": "Peito, Ombro e Tríceps",
        "weekdays": [1, 4],
        "exercises": [
          {"raw_name": "Supino reto com barra", "matched_exercise_slug": "barbell-bench-press", "sets": 4, "reps": "8-10", "rest_seconds": 90, "trainer_notes": "Controlar descida em 2 segundos, escápulas retraídas."},
          {"raw_name": "Supino inclinado halter", "matched_exercise_slug": "incline-dumbbell-press", "sets": 3, "reps": "10-12", "rest_seconds": 75, "trainer_notes": "Banco em 30 graus, pausa curta embaixo."},
          {"raw_name": "Crucifixo na máquina", "matched_exercise_slug": "machine-pec-deck", "sets": 3, "reps": "12-15", "rest_seconds": 60, "trainer_notes": "Segurar 1s no pico de contração."},
          {"raw_name": "Desenvolvimento com halteres", "matched_exercise_slug": "dumbbell-shoulder-press", "sets": 3, "reps": "10", "rest_seconds": 75, "trainer_notes": "Não arquear a lombar."},
          {"raw_name": "Elevação lateral", "matched_exercise_slug": "dumbbell-lateral-raise", "sets": 4, "reps": "12-15", "rest_seconds": 60, "trainer_notes": "Movimento limpo, sem balançar o tronco."},
          {"raw_name": "Tríceps pulley", "matched_exercise_slug": "triceps-pushdown", "sets": 3, "reps": "12", "rest_seconds": 60, "trainer_notes": "Cotovelos fixos ao lado do corpo."}
        ]
      },
      {
        "label": "B",
        "name": "Costas, Bíceps e Core",
        "weekdays": [2, 5],
        "exercises": [
          {"raw_name": "Puxada frente", "matched_exercise_slug": "lat-pulldown", "sets": 4, "reps": "10-12", "rest_seconds": 75, "trainer_notes": "Puxar até o topo do peito, abrindo o tórax."},
          {"raw_name": "Remada curvada barra", "matched_exercise_slug": "barbell-bent-over-row", "sets": 4, "reps": "8-10", "rest_seconds": 90, "trainer_notes": "Manter coluna neutra durante toda a série."},
          {"raw_name": "Remada baixa triângulo", "matched_exercise_slug": "seated-cable-row", "sets": 3, "reps": "12", "rest_seconds": 60, "trainer_notes": "Apertar as escápulas atrás por 1 segundo."},
          {"raw_name": "Rosca direta barra", "matched_exercise_slug": "barbell-biceps-curl", "sets": 3, "reps": "10-12", "rest_seconds": 60, "trainer_notes": "Descer totalmente o braço entre repetições."},
          {"raw_name": "Prancha abdominal", "matched_exercise_slug": "forearm-plank", "sets": 3, "reps": "45s", "rest_seconds": 45, "trainer_notes": "Abdômen e glúteos contraídos o tempo todo."}
        ]
      },
      {
        "label": "C",
        "name": "Pernas Completo",
        "weekdays": [3, 6],
        "exercises": [
          {"raw_name": "Agachamento livre", "matched_exercise_slug": "barbell-back-squat", "sets": 4, "reps": "8-10", "rest_seconds": 120, "trainer_notes": "Profundidade confortável mantendo calcanhares firmes."},
          {"raw_name": "Leg 45", "matched_exercise_slug": "leg-press-45", "sets": 4, "reps": "10-12", "rest_seconds": 90, "trainer_notes": "Não travar os joelhos no topo."},
          {"raw_name": "Cadeira extensora", "matched_exercise_slug": "leg-extension", "sets": 3, "reps": "12-15", "rest_seconds": 60, "trainer_notes": "Segurar 1s no topo em cada repetição."},
          {"raw_name": "Mesa flexora", "matched_exercise_slug": "lying-leg-curl", "sets": 3, "reps": "12", "rest_seconds": 60, "trainer_notes": "Quadril colado no banco."},
          {"raw_name": "Stiff com barra", "matched_exercise_slug": "barbell-stiff", "sets": 3, "reps": "10", "rest_seconds": 90, "trainer_notes": "Barra sempre próxima às pernas."}
        ]
      }
    ]
  }'::jsonb
),
(
  'INIC-01',
  'Adaptação Full Body AB',
  'Prof. Ana Souza',
  '{
    "title": "Adaptação Full Body AB",
    "trainer_name": "Prof. Ana Souza",
    "days": [
      {
        "label": "A",
        "name": "Corpo Todo - Foco Empurrar",
        "weekdays": [1, 4],
        "exercises": [
          {"raw_name": "Agachamento livre", "matched_exercise_slug": "barbell-back-squat", "sets": 3, "reps": "12", "rest_seconds": 75, "trainer_notes": "Focar primeiro na técnica com carga leve."},
          {"raw_name": "Supino reto barra", "matched_exercise_slug": "barbell-bench-press", "sets": 3, "reps": "12", "rest_seconds": 75, "trainer_notes": "Movimento constante e respiração fluida."},
          {"raw_name": "Puxada frente", "matched_exercise_slug": "lat-pulldown", "sets": 3, "reps": "12", "rest_seconds": 60, "trainer_notes": "Não puxar atrás da cabeça."},
          {"raw_name": "Prancha abdominal", "matched_exercise_slug": "forearm-plank", "sets": 3, "reps": "30s", "rest_seconds": 45, "trainer_notes": "Manter linha reta dos ombros aos calcanhares."}
        ]
      },
      {
        "label": "B",
        "name": "Corpo Todo - Foco Puxar",
        "weekdays": [2, 5],
        "exercises": [
          {"raw_name": "Leg press 45", "matched_exercise_slug": "leg-press-45", "sets": 3, "reps": "12", "rest_seconds": 75, "trainer_notes": "Pés na largura dos ombros."},
          {"raw_name": "Remada baixa triângulo", "matched_exercise_slug": "seated-cable-row", "sets": 3, "reps": "12", "rest_seconds": 60, "trainer_notes": "Peito aberto e ombros baixos."},
          {"raw_name": "Desenvolvimento halteres", "matched_exercise_slug": "dumbbell-shoulder-press", "sets": 3, "reps": "12", "rest_seconds": 60, "trainer_notes": "Subida controlada sem bater os halteres."},
          {"raw_name": "Mesa flexora", "matched_exercise_slug": "lying-leg-curl", "sets": 3, "reps": "12", "rest_seconds": 60, "trainer_notes": "Foco na descida lenta."}
        ]
      }
    ]
  }'::jsonb
)
on conflict (share_code) do update set
  title = excluded.title,
  trainer_name = excluded.trainer_name,
  payload = excluded.payload;
