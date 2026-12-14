package com.example.ui.navigation

object AppRoutes {
    // 5 Main Bottom Nav Destinations
    const val HOME = "home"
    const val ARCHIVE = "archive"
    const val FINANCE = "finance"
    const val SEARCH = "search"
    const val SETTINGS = "settings"

    // Category Screens
    const val CATEGORY_DETAIL = "category_detail/{categoryId}"
    const val NESTED_BROWSER = "nested_browser?parentId={parentId}"
    const val CREATE_CATEGORY = "create_category?parentId={parentId}"
    const val EDIT_CATEGORY = "edit_category/{categoryId}"
    const val CUSTOM_FIELD_EDITOR = "custom_field_editor/{categoryId}"

    // Record Screens
    const val RECORD_LIST = "record_list?categoryId={categoryId}&mode={mode}&tagId={tagId}"
    const val RECORD_DETAIL = "record_detail/{recordId}"
    const val CREATE_RECORD = "create_record?categoryId={categoryId}"
    const val EDIT_RECORD = "edit_record/{recordId}"

    // Attachment Screens
    const val ATTACHMENT_GALLERY = "attachment_gallery?recordId={recordId}&transactionId={transactionId}"
    const val IMAGE_VIEWER = "image_viewer/{attachmentId}"

    // Finance Screens
    const val TRANSACTION_LIST = "transaction_list?type={type}"
    const val ADD_INCOME = "add_income"
    const val ADD_EXPENSE = "add_expense"
    const val EDIT_TRANSACTION = "edit_transaction/{transactionId}"
    const val TRANSACTION_DETAIL = "transaction_detail/{transactionId}"

    // Search & Tags
    const val SEARCH_RESULTS = "search_results"
    const val TAGS_MANAGER = "tags_manager"

    // Backup, Security, Trash
    const val BACKUP = "backup"
    const val RESTORE = "restore"
    const val SECURITY_SETTINGS = "security_settings"
    const val TRASH = "trash"

    fun categoryDetail(categoryId: Long) = "category_detail/$categoryId"
    fun nestedBrowser(parentId: Long? = null) =
        if (parentId != null) "nested_browser?parentId=$parentId" else "nested_browser"
    fun createCategory(parentId: Long? = null) =
        if (parentId != null) "create_category?parentId=$parentId" else "create_category"
    fun editCategory(categoryId: Long) = "edit_category/$categoryId"
    fun customFieldEditor(categoryId: Long) = "custom_field_editor/$categoryId"

    fun recordList(categoryId: Long? = null, mode: String = "all", tagId: Long? = null): String {
        val parts = buildList {
            if (categoryId != null) add("categoryId=$categoryId")
            add("mode=$mode")
            if (tagId != null) add("tagId=$tagId")
        }
        return "record_list?${parts.joinToString("&")}"
    }

    fun recordDetail(recordId: Long) = "record_detail/$recordId"
    fun createRecord(categoryId: Long? = null) =
        if (categoryId != null) "create_record?categoryId=$categoryId" else "create_record"
    fun editRecord(recordId: Long) = "edit_record/$recordId"

    fun attachmentGallery(recordId: Long? = null, transactionId: Long? = null): String {
        val parts = buildList {
            if (recordId != null) add("recordId=$recordId")
            if (transactionId != null) add("transactionId=$transactionId")
        }
        return if (parts.isEmpty()) "attachment_gallery" else "attachment_gallery?${parts.joinToString("&")}"
    }

    fun imageViewer(attachmentId: Long) = "image_viewer/$attachmentId"
    fun transactionList(type: String? = null) =
        if (type != null) "transaction_list?type=$type" else "transaction_list"
    fun editTransaction(transactionId: Long) = "edit_transaction/$transactionId"
    fun transactionDetail(transactionId: Long) = "transaction_detail/$transactionId"
}
