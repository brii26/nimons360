package com.tit.nimonsapp.data.repository

import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.data.network.GetMeResponseDto
import com.tit.nimonsapp.data.network.LoginRequestDto
import com.tit.nimonsapp.data.network.LoginResponseDto
import com.tit.nimonsapp.data.network.UpdateMeRequestDto
import com.tit.nimonsapp.data.network.UpdateMeResponseDto
import com.tit.nimonsapp.data.network.UpdateMyPhotoResponseDto
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class AuthRepository {
    suspend fun login(
        email: String,
        password: String,
    ): LoginResponseDto =
        Api.auth
            .login(
                LoginRequestDto(
                    email = email,
                    password = password,
                ),
            ).data

    suspend fun getMe(token: String): GetMeResponseDto =
        Api.auth
            .getMe(
                authorization = "Bearer $token",
            ).data

    suspend fun updateMe(
        token: String,
        fullName: String,
    ): UpdateMeResponseDto =
        Api.auth
            .updateMe(
                authorization = "Bearer $token",
                request =
                    UpdateMeRequestDto(
                        fullName = fullName,
                    ),
            ).data

    suspend fun uploadProfilePhoto(
        token: String,
        byteArray: ByteArray,
        fileName: String,
    ): UpdateMyPhotoResponseDto {
        val requestFile = byteArray.toRequestBody("image/*".toMediaTypeOrNull(), 0, byteArray.size)
        val body = MultipartBody.Part.createFormData("photo", fileName, requestFile)
        return Api.auth
            .updateMyPhoto(
                authorization = "Bearer $token",
                photo = body,
            ).data
    }
}
