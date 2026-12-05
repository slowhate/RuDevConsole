package com.slowhate.rustoredevconsole.data.api

import com.slowhate.rustoredevconsole.data.model.AnswerRequest
import com.slowhate.rustoredevconsole.data.model.AnswerResponse
import com.slowhate.rustoredevconsole.data.model.Application
import com.slowhate.rustoredevconsole.data.model.ApplicationsResponse
import com.slowhate.rustoredevconsole.data.model.AuthRequest
import com.slowhate.rustoredevconsole.data.model.AuthResponse
import com.slowhate.rustoredevconsole.data.model.CommitResponse
import com.slowhate.rustoredevconsole.data.model.DraftRequest
import com.slowhate.rustoredevconsole.data.model.DraftResponse
import com.slowhate.rustoredevconsole.data.model.PublishSettingsRequest
import com.slowhate.rustoredevconsole.data.model.RatingResponse
import com.slowhate.rustoredevconsole.data.model.ReviewsResponse
import com.slowhate.rustoredevconsole.data.model.SimpleResponse
import com.slowhate.rustoredevconsole.data.model.UploadResponse
import com.slowhate.rustoredevconsole.data.model.VersionDetailResponse
import com.slowhate.rustoredevconsole.data.model.VersionsResponse
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface RustoreApi {

    @POST("public/auth")
    suspend fun auth(@Body body: AuthRequest): AuthResponse

    // Пока проверочный метод: если он отвечает — ключ и токен точно рабочие
    @GET("public/v1/application")
    suspend fun getApplications(): ApplicationsResponse

    @GET("public/v1/application/{packageName}/version")
    suspend fun getVersions(@Path("packageName") packageName: String): VersionsResponse

    @GET("public/v1/application/{packageName}/comment")
    suspend fun getReviews(
        @Path("packageName") packageName: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): ReviewsResponse

    @POST("public/v1/application/{packageName}/feedback")
    suspend fun answerReview(
        @Path("packageName") packageName: String,
        @Query("commentId") commentId: Long,
        @Body request: AnswerRequest
    ): AnswerResponse

    @POST("public/v1/application/{packageName}/version/{versionId}/commit")
    suspend fun commitVersion(
        @Path("packageName") packageName: String,
        @Path("versionId") versionId: Long,
        @Query("priorityUpdate") priorityUpdate: Int = 0
    ): CommitResponse

    @PATCH("public/v2/application/{packageName}/version/{versionId}")
    suspend fun editDraft(
        @Path("packageName") packageName: String,
        @Path("versionId") versionId: Long,
        @Body request: PublishSettingsRequest
    ): SimpleResponse

    @POST("public/v1/application/{packageName}/version/{versionId}/publish-settings")
    suspend fun setPublishSettings(
        @Path("packageName") packageName: String,
        @Path("versionId") versionId: Long,
        @Body request: PublishSettingsRequest
    ): SimpleResponse

    @POST("public/v1/application/{packageName}/version/{versionId}/publish")
    suspend fun publishVersion(
        @Path("packageName") packageName: String,
        @Path("versionId") versionId: Long
    ): SimpleResponse

    @DELETE("public/v1/application/{packageName}/version/{versionId}")
    suspend fun deleteDraft(
        @Path("packageName") packageName: String,
        @Path("versionId") versionId: Long
    ): SimpleResponse

    @POST("public/v1/application/{packageName}/version")
    suspend fun createDraft(
        @Path("packageName") packageName: String,
        @Body request: DraftRequest
    ): DraftResponse

    @Multipart
    @POST("public/v1/application/{packageName}/version/{versionId}/apk")
    suspend fun uploadApk(
        @Path("packageName") packageName: String,
        @Path("versionId") versionId: Long,
        @Query("isMainApk") isMainApk: Boolean = true,
        @Query("servicesType") servicesType: String = "Unknown",
        @Part file: MultipartBody.Part
    ): UploadResponse

    @Multipart
    @POST("public/v1/application/{packageName}/version/{versionId}/aab")
    suspend fun uploadAab(
        @Path("packageName") packageName: String,
        @Path("versionId") versionId: Long,
        @Part file: MultipartBody.Part
    ): UploadResponse

    @GET("public/v2/application/{packageName}/version/{versionId}")
    suspend fun getVersionDetail(
        @Path("packageName") packageName: String,
        @Path("versionId") versionId: Long
    ): VersionDetailResponse

    @GET("public/v1/application/{packageName}/comment/statistic")
    suspend fun getRating(
        @Path("packageName") packageName: String
    ): RatingResponse

}


