package com.vp.pockposdockconnectapp.kpos.api

import com.vp.pockposdockconnectapp.kpos.model.*

/**
 * KPOS API Service Interface
 * 
 * Defines all KPOS API endpoints as suspend functions for coroutine-based async calls.
 * This interface follows clean architecture principles and can be implemented by
 * different HTTP clients (OkHttp, Retrofit, Ktor, etc.)
 */
interface KPosApiService {

    // ==========================================================================
    // Authentication
    // ==========================================================================

    /**
     * Sign in to the KPOS terminal
     * POST /v2/pos/sign
     * 
     * @param request Sign-in request with app credentials
     * @return Response with sign-in data (RSA public key for encryption)
     */
    suspend fun signIn(request: SignInRequest): KPosResponse<SignInData>

    // ==========================================================================
    // Sales Operations
    // ==========================================================================

    /**
     * Initiate a sales transaction
     * POST /v2/pos/sales
     * 
     * @param request Sales request with amount and order details
     * @return Response with transaction data
     */
    suspend fun sales(request: SalesRequest): KPosResponse<TransactionData>

    /**
     * Cancel (void) a sales transaction
     * POST /v2/pos/sales/cancel
     * 
     * @param request Cancel request with reference to original transaction
     * @return Response with cancellation data
     */
    suspend fun salesCancel(request: SalesCancelRequest): KPosResponse<TransactionData>

    /**
     * Refund a sales transaction
     * POST /v2/pos/sales/refund
     * 
     * @param request Refund request with amount and reference details
     * @return Response with refund transaction data
     */
    suspend fun salesRefund(request: SalesRefundRequest): KPosResponse<TransactionData>

    /**
     * Close a pending sales transaction
     * POST /v2/pos/sales/close
     * 
     * @param request Close request with reference to pending transaction
     * @return Response with close confirmation
     */
    suspend fun salesClose(request: SalesCloseRequest): KPosResponse<TransactionData>

    /**
     * Query transaction status
     * GET /v2/pos/query
     * 
     * @param request Query parameters
     * @return Response with transaction data
     */
    suspend fun query(request: QueryRequest): KPosResponse<TransactionData>

    // ==========================================================================
    // Tip Operations
    // ==========================================================================

    /**
     * Adjust tip for a transaction
     * POST /v2/pos/tip/adjustment
     * 
     * @param request Tip adjustment request
     * @return Response with updated transaction data
     */
    suspend fun tipAdjustment(request: TipAdjustmentRequest): KPosResponse<TransactionData>

    /**
     * Cancel a tip adjustment
     * POST /v2/pos/tip/adjustment/cancel
     * 
     * @param request Tip adjustment cancel request
     * @return Response with cancellation data
     */
    suspend fun tipAdjustmentCancel(request: TipAdjustmentCancelRequest): KPosResponse<TransactionData>

    // ==========================================================================
    // Pre-Authorization Operations
    // ==========================================================================

    /**
     * Create a pre-authorization
     * POST /v2/pos/preauth
     * 
     * @param request Pre-auth request with amount
     * @return Response with pre-auth data
     */
    suspend fun preAuth(request: PreAuthRequest): KPosResponse<TransactionData>

    /**
     * Adjust (increase) a pre-authorization amount
     * POST /v2/pos/preauth/adjustment
     * 
     * @param request Pre-auth adjustment request
     * @return Response with updated pre-auth data
     */
    suspend fun preAuthAdjustment(request: PreAuthAdjustmentRequest): KPosResponse<TransactionData>

    /**
     * Cancel a pre-authorization
     * POST /v2/pos/preauth/cancel
     * 
     * @param request Pre-auth cancel request
     * @return Response with cancellation data
     */
    suspend fun preAuthCancel(request: PreAuthCancelRequest): KPosResponse<TransactionData>

    /**
     * Complete (capture) a pre-authorization
     * POST /v2/pos/preauth/complete
     * 
     * @param request Pre-auth complete request with final amount
     * @return Response with completion data
     */
    suspend fun preAuthComplete(request: PreAuthCompleteRequest): KPosResponse<TransactionData>

    /**
     * Cancel a pre-authorization completion
     * POST /v2/pos/preauth/complete/cancel
     * 
     * @param request Pre-auth complete cancel request
     * @return Response with cancellation data
     */
    suspend fun preAuthCompleteCancel(request: PreAuthCompleteCancelRequest): KPosResponse<TransactionData>

    // ==========================================================================
    // Settlement Operations
    // ==========================================================================

    /**
     * Initiate settlement (batch close)
     * POST /v2/pos/settlement
     * 
     * @param request Settlement request with print options
     * @return Response with settlement result
     */
    suspend fun settlement(request: SettlementRequest): KPosResponse<Unit>

    /**
     * Query settlement data
     * GET /v2/pos/query/settlement
     * 
     * @param request Settlement query parameters (current or previous batch)
     * @return Response with settlement data per payment method
     */
    suspend fun querySettlement(request: QuerySettlementRequest): SettlementQueryResponse

    // ==========================================================================
    // Print Operations
    // ==========================================================================

    /**
     * Execute a custom print job
     * POST /v2/pos/print
     * 
     * @param request Print request with print steps
     * @return Response with print job status
     */
    suspend fun print(request: PrintRequest): KPosResponse<Unit>

    // ==========================================================================
    // Status & Action Operations (Kiosk Mode)
    // ==========================================================================

    /**
     * Query terminal status
     * GET /v2/pos/status/query
     * 
     * @return Response with status code (91000 = Normal, 50002 = Busy)
     */
    suspend fun queryStatus(): StatusQueryResponse

    /**
     * Execute terminal action (Kiosk mode only)
     * POST /v2/pos/action
     * 
     * @param request Action request
     * @return Response with action result
     */
    suspend fun action(request: ActionRequest): ActionResponse
}
