package dev.samandar.propertymanager.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.samandar.propertymanager.data.local.AppDatabase
import dev.samandar.propertymanager.data.local.dao.*
import dev.samandar.propertymanager.data.repository.*
import dev.samandar.propertymanager.domain.repository.*
import javax.inject.Singleton





@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // 1. Database instansiyasini ta'minlash
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }

    // 2. DAO larni ta'minlash
    @Provides
    fun provideRoomDao(db: AppDatabase): RoomDao = db.roomDao()

    @Provides
    fun provideTenantDao(db: AppDatabase): TenantDao = db.tenantDao()

    @Provides
    fun provideContractDao(db: AppDatabase): ContractDao = db.contractDao()

    @Provides
    fun providePaymentDao(db: AppDatabase): PaymentDao = db.paymentDao()

    @Provides
    fun provideHouseDao(db: AppDatabase): HouseDao = db.houseDao() // 👈 HouseDao ni qo'shib qo'ydik


    // 3. Repository larni ta'minlash (Interface -> Impl)
    @Provides
    @Singleton
    fun provideRoomRepository(dao: RoomDao, db: AppDatabase): RoomRepository =
        RoomRepositoryImpl(dao, db) // Repository impl ichida kerak bo'lsa db ni yuborish yaxshi

    @Provides
    @Singleton
    fun provideTenantRepository(dao: TenantDao): TenantRepository = TenantRepositoryImpl(dao)

    @Provides
    @Singleton
    fun provideContractRepository(dao: ContractDao,paymentDao: PaymentDao): ContractRepository = ContractRepositoryImpl(dao,paymentDao)

    @Provides
    @Singleton
    fun providePaymentRepository(dao: PaymentDao): PaymentRepository = PaymentRepositoryImpl(dao)

    @Provides
    @Singleton
    fun provideHouseRepository(
        houseDao: HouseDao,
        roomDao: RoomDao,
        paymentDao: PaymentDao,
        contractDao: ContractDao
    ): HouseRepository = HouseRepositoryImpl(
        houseDao = houseDao,
        roomDao = roomDao,
        paymentDao = paymentDao,
        contractDao = contractDao
    )

    @Provides
    @Singleton
    fun provideUserRepository(
        dao: PaymentDao,
        contractDao: ContractDao,
        tenantDao: TenantDao,
    ): CalendarRepository = CalendarRepositoryImpl(
        dao,
        contractDao = contractDao,
        tenantDao = tenantDao,
    )



    @Provides
    @Singleton
    fun provideRoomDatabase(appDatabase: AppDatabase): androidx.room.RoomDatabase {
        return appDatabase
    }
}
