package ru.mirea.datacenter.android.net;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;
import retrofit2.http.Streaming;
import ru.mirea.datacenter.android.model.AdminDto.AuditView;
import ru.mirea.datacenter.android.model.AdminDto.TempPasswordResponse;
import ru.mirea.datacenter.android.model.AdminDto.UserRequest;
import ru.mirea.datacenter.android.model.AdminDto.UserView;
import ru.mirea.datacenter.android.model.AuthDto.ChangePasswordRequest;
import ru.mirea.datacenter.android.model.AuthDto.LoginRequest;
import ru.mirea.datacenter.android.model.AuthDto.RefreshRequest;
import ru.mirea.datacenter.android.model.AuthDto.TokenResponse;
import ru.mirea.datacenter.android.model.PageResponse;
import ru.mirea.datacenter.android.model.RefDto.DataCenterRequest;
import ru.mirea.datacenter.android.model.RefDto.DataCenterView;
import ru.mirea.datacenter.android.model.StatsDto.Summary;
import ru.mirea.datacenter.android.model.VpsDto.BulkRequest;
import ru.mirea.datacenter.android.model.VpsDto.BulkResult;
import ru.mirea.datacenter.android.model.VpsDto.ImportApplyRequest;
import ru.mirea.datacenter.android.model.VpsDto.ImportPreview;
import ru.mirea.datacenter.android.model.VpsDto.ImportResult;
import ru.mirea.datacenter.android.model.VpsDto.NoteRequest;
import ru.mirea.datacenter.android.model.VpsDto.NoteView;
import ru.mirea.datacenter.android.model.VpsDto.VpsRequest;
import ru.mirea.datacenter.android.model.VpsDto.VpsView;

public interface DataCenterApi {

    @POST("auth/login")
    Call<TokenResponse> login(@Body LoginRequest request);

    @POST("auth/refresh")
    Call<TokenResponse> refresh(@Body RefreshRequest request);

    @POST("auth/logout")
    Call<Void> logout(@Body RefreshRequest request);

    @GET("auth/me")
    Call<UserView> me();

    @POST("auth/change-password")
    Call<TokenResponse> changePassword(@Body ChangePasswordRequest request);

    @GET("vps")
    Call<PageResponse<VpsView>> listVps(@QueryMap Map<String, String> params);

    @GET("vps/{id}")
    Call<VpsView> getVps(@Path("id") String id);

    @POST("vps")
    Call<VpsView> createVps(@Body VpsRequest request);

    @PUT("vps/{id}")
    Call<VpsView> updateVps(@Path("id") String id, @Body VpsRequest request);

    @DELETE("vps/{id}")
    Call<Void> archiveVps(@Path("id") String id);

    @POST("vps/{id}/restore")
    Call<VpsView> restoreVps(@Path("id") String id);

    @DELETE("vps/{id}/permanent")
    Call<Void> deleteVps(@Path("id") String id);

    @POST("vps/bulk")
    Call<BulkResult> bulk(@Body BulkRequest request);

    @Multipart
    @POST("vps/import/preview")
    Call<ImportPreview> importPreview(@Part MultipartBody.Part file, @Part("mode") RequestBody mode);

    @POST("vps/import/apply")
    Call<ImportResult> importApply(@Body ImportApplyRequest request);

    @Streaming
    @GET("vps/export")
    Call<ResponseBody> exportCsv(@QueryMap Map<String, String> params);

    @GET("vps/{id}/notes")
    Call<List<NoteView>> notes(@Path("id") String vpsId);

    @POST("vps/{id}/notes")
    Call<NoteView> createNote(@Path("id") String vpsId, @Body NoteRequest request);

    @PUT("vps/{id}/notes/{noteId}")
    Call<NoteView> updateNote(@Path("id") String vpsId, @Path("noteId") String noteId, @Body NoteRequest request);

    @DELETE("vps/{id}/notes/{noteId}")
    Call<Void> deleteNote(@Path("id") String vpsId, @Path("noteId") String noteId);

    @GET("data-centers")
    Call<List<DataCenterView>> dataCenters(@Query("activeOnly") boolean activeOnly);

    @POST("data-centers")
    Call<DataCenterView> createDataCenter(@Body DataCenterRequest request);

    @PUT("data-centers/{id}")
    Call<DataCenterView> updateDataCenter(@Path("id") String id, @Body DataCenterRequest request);

    @GET("analytics/summary")
    Call<Summary> summary();

    @GET("admin/users")
    Call<PageResponse<UserView>> users(@Query("page") int page, @Query("size") int size);

    @POST("admin/users")
    Call<UserView> createUser(@Body UserRequest request);

    @PUT("admin/users/{id}")
    Call<UserView> updateUser(@Path("id") String id, @Body UserRequest request);

    @POST("admin/users/{id}/reset-password")
    Call<TempPasswordResponse> resetPassword(@Path("id") String id);

    @GET("admin/audit")
    Call<PageResponse<AuditView>> audit(@Query("q") String query, @Query("page") int page, @Query("size") int size);
}
