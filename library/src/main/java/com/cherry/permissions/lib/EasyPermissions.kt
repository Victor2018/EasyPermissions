package com.cherry.permissions.lib

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import androidx.annotation.Size
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.cherry.permissions.lib.annotations.AfterPermissionGranted
import com.cherry.permissions.lib.helpers.base.PermissionsHelper
import com.cherry.permissions.lib.models.PermissionRequest
import com.cherry.permissions.lib.utils.AnnotationsUtils
import com.cherry.permissions.lib.utils.PermissionRequestCode.REQUEST_CODE_STORAGE_PERMISSION

/**
 * Utility to request and check System permissions for apps targeting Android M (API &gt;= 23).
 */
@Suppress("UNUSED")
object EasyPermissions {
    const val TAG = "EasyPermissions"

    /**
     * Callback interface to receive the results of `EasyPermissions.requestPermissions()` calls.
     */
    interface PermissionCallbacks : ActivityCompat.OnRequestPermissionsResultCallback {

        fun onPermissionsGranted(requestCode: Int, perms: List<String>)

        fun onPermissionsDenied(requestCode: Int, perms: List<String>)
    }

    /**
     * Callback interface to receive button clicked events of the rationale dialog
     */
    interface RationaleCallbacks {
        fun onRationaleAccepted(requestCode: Int)

        fun onRationaleDenied(requestCode: Int)
    }

    /**
     * @param android13MediaType 0: all,1:images, 2:audio, 3:video,4: images & video
     */
    fun hasStoragePermission(context: Context?,android13MediaType: Int? = 0): Boolean {
        val hasWritePermission = hasPermissions(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        val hasReadPermission = hasPermissions(context, Manifest.permission.READ_EXTERNAL_STORAGE)
        val hasReadImages = hasPermissions(context, Manifest.permission.READ_MEDIA_IMAGES)
        val hasReadAudio = hasPermissions(context, Manifest.permission.READ_MEDIA_AUDIO)
        val hasReadVideo = hasPermissions(context, Manifest.permission.READ_MEDIA_VIDEO)

        val hasRWPermission = hasWritePermission && hasReadPermission

        var has13ReadPermission = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (android13MediaType == 1) {
                has13ReadPermission = hasReadImages
            } else if (android13MediaType == 2) {
                has13ReadPermission = hasReadAudio
            } else if (android13MediaType == 3) {
                has13ReadPermission = hasReadVideo
            } else if (android13MediaType == 4) {
                has13ReadPermission = hasReadImages && hasReadVideo
            } else {
                has13ReadPermission = hasReadImages && hasReadAudio && hasReadVideo
            }
        }

        var isExternalStorageManager = false
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R) {
            isExternalStorageManager = Environment.isExternalStorageManager()
        }

        Log.e(TAG,"hasStoragePermission()-hasRWPermission = $hasRWPermission")
        Log.e(TAG,"hasStoragePermission()-isExternalStorageManager = $isExternalStorageManager")

        return hasRWPermission || isExternalStorageManager || has13ReadPermission
    }

    /**
     * @param android13MediaType 0: all,1:images, 2:audio, 3:video,4: images & video
     */
    fun requestStoragePermission(host: Activity,
                                 rationale: String,
                                 requestCode: Int,
                                 android13MediaType: Int? = 0) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val android13Permissions = when (android13MediaType) {
                1 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
                2 -> arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
                3 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
                4 -> arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO)
                else -> arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.READ_MEDIA_VIDEO
                )
            }
            requestPermissions(
                host,
                rationale,
                requestCode,
                *android13Permissions
            )
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R) {
            requestPermissions(
                host,
                rationale,
                requestCode,
                Manifest.permission.MANAGE_EXTERNAL_STORAGE
            )
        } else {
            requestPermissions(
                host,
                rationale,
                requestCode,
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }
    }

    /**
     * @param android13MediaType 0: all,1:images, 2:audio, 3:video,4: images & video
     */
    fun requestStoragePermission(host: Fragment,
                                 rationale: String,
                                 requestCode: Int,
                                 android13MediaType: Int? = 0) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val android13Permissions = when (android13MediaType) {
                1 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
                2 -> arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
                3 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
                4 -> arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO)
                else -> arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.READ_MEDIA_VIDEO
                )
            }
            requestPermissions(
                host,
                rationale,
                requestCode,
                *android13Permissions
            )
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R) {
            requestPermissions(
                host,
                rationale,
                requestCode,
                Manifest.permission.MANAGE_EXTERNAL_STORAGE
            )
        } else {
            requestPermissions(
                host,
                rationale,
                requestCode,
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }
    }

    private fun requestManageExternalStorage(host: Activity) {
        Log.e(TAG,"requestAndroid11StoragePermission()......")
        try {
            // 必须引导用户到系统设置页面
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
            intent.data = Uri.parse("package:${host.packageName ?: ""}")
            host.startActivityForResult(intent,REQUEST_CODE_STORAGE_PERMISSION)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun requestManageExternalStorage(host: Fragment) {
        Log.e(TAG,"requestAndroid11StoragePermission()......")
        try {
            // 必须引导用户到系统设置页面
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
            intent.data = Uri.parse("package:${host.activity?.packageName ?: ""}")
            host.startActivityForResult(intent,REQUEST_CODE_STORAGE_PERMISSION)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Check if the calling context has a set of permissions.
     *
     * @param context the calling context.
     * @param perms one ore more permissions, such as [Manifest.permission.CAMERA].
     * @return true if all permissions are already granted, false if at least one permission is not
     * yet granted.
     * @see Manifest.permission
     */
    @JvmStatic
    fun hasPermissions(
        context: Context?,
        @Size(min = 1) vararg perms: String
    ): Boolean {
        // Always return true for SDK < M, let the system deal with the permissions
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            Log.w(TAG, "hasPermissions: API version < M, returning true by default")
            return true
        }

        context?.let {
            return perms.all { perm ->
                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R &&
                    TextUtils.equals(Manifest.permission.MANAGE_EXTERNAL_STORAGE,perm)) {
                    Environment.isExternalStorageManager()
                } else {
                    ContextCompat.checkSelfPermission(it, perm) == PackageManager.PERMISSION_GRANTED
                }
            }
        } ?: run {
            throw IllegalArgumentException("Can't check permissions for null context")
        }
    }

    /**
     * Request a set of permissions, showing a rationale if the system requests it.
     *
     * @param host requesting context.
     * @param rationale a message explaining why the application needs this set of permissions;
     * will be displayed if the user rejects the request the first time.
     * @param requestCode request code to track this request, must be &lt; 256.
     * @param perms a set of permissions to be requested.
     * @see Manifest.permission
     */
    @JvmStatic
    fun requestPermissions(
        host: Activity,
        rationale: String,
        requestCode: Int,
        @Size(min = 1) vararg perms: String
    ) {
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R &&
            requestCode == REQUEST_CODE_STORAGE_PERMISSION) {
            requestManageExternalStorage(host)
            return
        }
        val request = PermissionRequest.Builder(host)
            .code(requestCode)
            .perms(perms)
            .rationale(rationale)
            .build()
        requestPermissions(host, request)
    }

    /**
     * Request permissions from a Support Fragment with standard OK/Cancel buttons.
     *
     * @see .requestPermissions
     */
    @JvmStatic
    fun requestPermissions(
        host: Fragment,
        rationale: String,
        requestCode: Int,
        @Size(min = 1) vararg perms: String
    ) {
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R &&
            requestCode == REQUEST_CODE_STORAGE_PERMISSION) {
            requestManageExternalStorage(host)
            return
        }
        val request = PermissionRequest.Builder(host.context)
            .code(requestCode)
            .perms(perms)
            .rationale(rationale)
            .build()
        requestPermissions(host, request)
    }

    /**
     * Request a set of permissions.
     *
     * @param host requesting context.
     * @param request the permission request
     * @see PermissionRequest
     */
    @JvmStatic
    fun requestPermissions(
        host: Fragment,
        request: PermissionRequest
    ) {
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R &&
            request.code == REQUEST_CODE_STORAGE_PERMISSION) {
            requestManageExternalStorage(host)
            return
        }
        // Check for permissions before dispatching the request
        if (hasPermissions(host.context, *request.perms)) {
            notifyAlreadyHasPermissions(host, request.code, request.perms)
        } else {
            PermissionsHelper.newInstance(host).requestPermissions(request)
        }
    }

    /**
     * Request a set of permissions.
     *
     * @param host requesting context.
     * @param request the permission request
     * @see PermissionRequest
     */
    @JvmStatic
    fun requestPermissions(
        host: Activity,
        request: PermissionRequest
    ) {
        // Check for permissions before dispatching the request
        Log.e(TAG,"requestPermissions()......")
        if (hasPermissions(host, *request.perms)) {
            Log.e(TAG,"requestPermissions()......hasPermissions")
            notifyAlreadyHasPermissions(host, request.code, request.perms)
        } else {
            PermissionsHelper.newInstance(host).requestPermissions(request)
        }
    }

    /**
     * Handle the result of a permission request, should be called from the calling [Activity]'s
     * [ActivityCompat.OnRequestPermissionsResultCallback.onRequestPermissionsResult] method.
     *
     * If any permissions were granted or denied, the `object` will receive the appropriate
     * callbacks through [PermissionCallbacks] and methods annotated with [AfterPermissionGranted]
     * will be run if appropriate.
     *
     * @param requestCode requestCode argument to permission result callback.
     * @param permissions permissions argument to permission result callback.
     * @param grantResults grantResults argument to permission result callback.
     * @param receivers an array of objects that have a method annotated with
     * [AfterPermissionGranted] or implement [PermissionCallbacks].
     */
    @JvmStatic
    fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
        vararg receivers: Any
    ) {
        Log.e(TAG,"onRequestPermissionsResult()......")
        val groupedPermissionsResult = grantResults
            .zip(permissions)
            .groupBy({ it.first }, { it.second })

        val grantedList = groupedPermissionsResult[PackageManager.PERMISSION_GRANTED] ?: emptyList()
        val deniedList = groupedPermissionsResult[PackageManager.PERMISSION_DENIED] ?: emptyList()

        permissions.forEach {
            Log.e(TAG,"onRequestPermissionsResult()......permission = $it")
        }

        receivers.forEach { receiver ->
            if (receiver is PermissionCallbacks) {
                if (grantedList.isNotEmpty()) {
                    Log.e(TAG,"onRequestPermissionsResult()......grantedList.isNotEmpty")
                    receiver.onPermissionsGranted(requestCode, grantedList)
                }

                if (deniedList.isNotEmpty()) {
                    Log.e(TAG,"onRequestPermissionsResult()......deniedList.isNotEmpty")
                    receiver.onPermissionsDenied(requestCode, deniedList)
                }
            }

            if (grantedList.isNotEmpty() && deniedList.isEmpty()) {
                Log.e(TAG,"onRequestPermissionsResult()......requestCode = $requestCode")
                AnnotationsUtils.notifyAnnotatedMethods(receiver, AfterPermissionGranted::class) {
                    it.value == requestCode
                }
            }
        }
    }

    @JvmStatic
    fun onActivityResult(receiver: PermissionCallbacks,requestCode: Int, resultCode: Int, data: Intent?) {
        Log.e(TAG,"onActivityResult()......")
        if (requestCode == REQUEST_CODE_STORAGE_PERMISSION) {
            // 再次检查用户是否在设置中授予了权限
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R) {
                if (Environment.isExternalStorageManager()) {
                    receiver.onPermissionsGranted(requestCode,arrayListOf(Manifest.permission.MANAGE_EXTERNAL_STORAGE))
                    AnnotationsUtils.notifyAnnotatedMethods(receiver, AfterPermissionGranted::class) {
                        it.value == requestCode
                    }
                } else {
                    receiver.onPermissionsDenied(requestCode,arrayListOf(Manifest.permission.MANAGE_EXTERNAL_STORAGE))
                    AnnotationsUtils.notifyAnnotatedMethods(receiver, AfterPermissionGranted::class) {
                        it.value == requestCode
                    }
                }
            }
        }
    }

    /**
     * Check if at least one permission in the list of denied permissions has been permanently
     * denied (user clicked "Never ask again").
     *
     * **Note**: Due to a limitation in the information provided by the Android
     * framework permissions API, this method only works after the permission
     * has been denied and your app has received the onPermissionsDenied callback.
     * Otherwise the library cannot distinguish permanent denial from the
     * "not yet denied" case.
     *
     * @param host context requesting permissions.
     * @param deniedPerms list of denied permissions, usually from
     * [PermissionCallbacks.onPermissionsDenied]
     * @return `true` if at least one permission in the list was permanently denied.
     */
    @JvmStatic
    fun somePermissionPermanentlyDenied(
        host: Activity,
        deniedPerms: List<String>
    ): Boolean {
        return PermissionsHelper.newInstance(host).somePermissionPermanentlyDenied(deniedPerms)
    }

    /**
     * @see .somePermissionPermanentlyDenied
     */
    @JvmStatic
    fun somePermissionPermanentlyDenied(
        host: Fragment,
        deniedPerms: List<String>
    ): Boolean {
        return PermissionsHelper.newInstance(host).somePermissionPermanentlyDenied(deniedPerms)
    }

    /**
     * See if some denied permission has been permanently denied.
     *
     * @param host requesting context.
     * @param perms array of permissions.
     * @return true if the user has previously denied any of the `perms` and we should show a
     * rationale, false otherwise.
     */
    @JvmStatic
    fun somePermissionDenied(
        host: Activity,
        @Size(min = 1) vararg perms: String
    ): Boolean {
        return PermissionsHelper.newInstance(host).somePermissionDenied(perms)
    }

    /**
     * @see .somePermissionDenied
     */
    @JvmStatic
    fun somePermissionDenied(
        host: Fragment,
        @Size(min = 1) vararg perms: String
    ): Boolean {
        return PermissionsHelper.newInstance(host).somePermissionDenied(perms)
    }

    /**
     * Check if a permission has been permanently denied (user clicked "Never ask again").
     *
     * @param host context requesting permissions.
     * @param deniedPerms denied permission.
     * @return `true` if the permissions has been permanently denied.
     */
    @JvmStatic
    fun permissionPermanentlyDenied(
        host: Activity,
        deniedPerms: String
    ): Boolean {
        return PermissionsHelper.newInstance(host).permissionPermanentlyDenied(deniedPerms)
    }

    /**
     * @see .permissionPermanentlyDenied
     */
    @JvmStatic
    fun permissionPermanentlyDenied(
        host: Fragment,
        deniedPerms: String
    ): Boolean {
        return PermissionsHelper.newInstance(host).permissionPermanentlyDenied(deniedPerms)
    }

    // ============================================================================================
    //  Private Methods
    // ============================================================================================

    /**
     * Run permission callbacks on an object that requested permissions but already has them by
     * simulating [PackageManager.PERMISSION_GRANTED].
     *
     * @param receiver the object requesting permissions.
     * @param requestCode the permission request code.
     * @param perms a list of permissions requested.
     */
    private fun notifyAlreadyHasPermissions(
        receiver: Any,
        requestCode: Int,
        perms: Array<out String>
    ) {
        val grantResults = IntArray(perms.size) { PackageManager.PERMISSION_GRANTED }
        onRequestPermissionsResult(requestCode, perms, grantResults, receiver)
    }
}