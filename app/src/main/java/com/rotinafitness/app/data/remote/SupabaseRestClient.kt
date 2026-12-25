package com.rotinafitness.app.data.remote

import com.rotinafitness.app.BuildConfig
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.WorkoutImportPayload
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

@Serializable
private data class RemoteTemplateRow(
    @SerialName("share_code") val shareCode: String,
    val title: String,
    @SerialName("trainer_name") val trainerName: String = "Personal Trainer",
    val payload: WorkoutImportPayload
)

@Serializable
private data class RemoteExerciseRow(
    val slug: String,
    @SerialName("name_pt") val namePt: String,
    @SerialName("aliases_pt") val aliasesPt: List<String> = emptyList(),
    val category: String = "strength",
    val equipment: String = "Peso corporal",
    @SerialName("primary_muscles") val primaryMuscles: List<String> = emptyList(),
    @SerialName("secondary_muscles") val secondaryMuscles: List<String> = emptyList(),
    @SerialName("instructions_pt") val instructionsPt: List<String> = emptyList(),
    @SerialName("common_mistakes_pt") val commonMistakesPt: List<String> = emptyList(),
    @SerialName("media_url") val mediaUrl: String? = null
)

@Serializable
private data class ParseWorkoutRequest(
    val text: String? = null,
    val shareCode: String? = null,
    val trainerName: String? = null
)

class SupabaseRestClient(
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/'),
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()
) {
    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(jsonConfig)
        }
    }

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && anonKey.isNotEmpty()

    suspend fun fetchTemplateByShareCode(shareCode: String): Result<WorkoutImportPayload> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val normalized = shareCode.trim().uppercase()
        val response = client.get("$baseUrl/rest/v1/shared_workout_templates") {
            url {
                parameters.append("share_code", "eq.$normalized")
                parameters.append("select", "share_code,title,trainer_name,payload")
                parameters.append("limit", "1")
            }
            header("apikey", anonKey)
            header("Authorization", "Bearer $anonKey")
        }
        check(response.status.isSuccess()) { "Erro HTTP ${response.status.value} ao buscar código." }
        val rows: List<RemoteTemplateRow> = response.body()
        rows.firstOrNull()?.payload ?: error("Código '$normalized' não encontrado no Supabase.")
    }

    suspend fun invokeParseWorkoutEdgeFunction(
        rawText: String,
        trainerName: String = "Personal Trainer"
    ): Result<WorkoutImportPayload> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val response = client.post("$baseUrl/functions/v1/parse-workout") {
            header("apikey", anonKey)
            header("Authorization", "Bearer $anonKey")
            contentType(ContentType.Application.Json)
            setBody(ParseWorkoutRequest(text = rawText, trainerName = trainerName))
        }
        check(response.status.isSuccess()) { "Edge Function retornou HTTP ${response.status.value}." }
        response.body<WorkoutImportPayload>()
    }

    suspend fun fetchRemoteExerciseCatalog(): Result<List<ExerciseGuide>> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val response = client.get("$baseUrl/rest/v1/exercises") {
            url {
                parameters.append("select", "slug,name_pt,aliases_pt,category,equipment,primary_muscles,secondary_muscles,instructions_pt,common_mistakes_pt,media_url")
                parameters.append("order", "name_pt.asc")
            }
            header("apikey", anonKey)
            header("Authorization", "Bearer $anonKey")
        }
        check(response.status.isSuccess()) { "Erro HTTP ${response.status.value} ao baixar catálogo." }
        response.body<List<RemoteExerciseRow>>().map {
            ExerciseGuide(
                slug = it.slug,
                namePt = it.namePt,
                aliasesPt = it.aliasesPt,
                category = it.category,
                equipment = it.equipment,
                primaryMuscles = it.primaryMuscles,
                secondaryMuscles = it.secondaryMuscles,
                instructionsPt = it.instructionsPt,
                commonMistakesPt = it.commonMistakesPt,
                mediaUrl = it.mediaUrl
            )
        }
    }

    suspend fun pushRowsToTable(
        tableName: String,
        rows: List<JsonObject>,
        accessToken: String? = null
    ): Result<Unit> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        if (rows.isEmpty()) return@runCatching
        val bearer = accessToken?.takeIf { it.isNotBlank() } ?: anonKey
        val response = client.post("$baseUrl/rest/v1/$tableName") {
            header("apikey", anonKey)
            header("Authorization", "Bearer $bearer")
            header("Prefer", "resolution=merge-duplicates")
            contentType(ContentType.Application.Json)
            setBody(rows)
        }
        check(response.status.isSuccess()) {
            "Falha ao sincronizar '$tableName' (HTTP ${response.status.value}). Verifique RLS/autenticação."
        }
    }
}
